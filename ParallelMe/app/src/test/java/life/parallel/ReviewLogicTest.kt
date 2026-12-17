package life.parallel

import org.junit.Assert.*
import org.junit.Test

class ReviewLogicTest {
    private val day = "2026-12-19"
    private val plan = Wish(goal = "看一看", known = questions.keys)

    @Test fun weeklyAndCommuteAreIndependent() {
        val a = parse("每周90分钟，通勤30分钟", plan)
        assertEquals(1.5, a.hours, .001)
        assertEquals(30, a.commute)
        val b = parse("每周改成两小时", a)
        assertEquals(2.0, b.hours, .001)
        assertEquals(30, b.commute)
        val c = parse("通勤改成四十分钟", b)
        assertEquals(2.0, c.hours, .001)
        assertEquals(40, c.commute)
        assertEquals(a, parse("单程半小时，每周一个半小时", plan))
        assertEquals(a, parse("每周一小时三十分钟，通勤半小时", plan))
        assertTrue(parseDurations("30分钟").ambiguous)
        assertEquals(1.5, parse("90分钟", Wish(known=setOf("career","goal"))).hours, .001)
        assertEquals(2.0, parse("每周2小时，单程0分钟", plan).hours, .001)
        assertEquals(0, parse("每周2小时，单程0分钟", plan).commute)
    }

    @Test fun daysAndChaptersSurviveReorderAndDeletion() {
        val j = Job("窗景", 30, day, slot=0)
        val other = j.copy(title="别的职业", key="coffee", career=1)
        val d = Life(jobs = listOf(j,other))
        assertEquals(listOf(j), chapters(d, day).mapNotNull { it.task })
        assertEquals(0, chapters(d, day.plusDays(2)).count { it.task != null })
        val saved = d.copy(bookmarks = mapOf("0/$day" to j.key))
        assertEquals(2, saved.resumePosition(day))
        assertEquals(0, saved.resumePosition(day.plusDays(1)))
        assertEquals(0, saved.copy(wish=Wish(career=1)).resumePosition(day))
        val first = j.copy(key = "prior")
        assertEquals(3, saved.copy(jobs = listOf(first,j)).resumePosition(day))
        assertEquals(0, saved.withoutTask(j).resumePosition(day))
        val second = chapters(d,day)[1].bookmark()
        assertEquals(1, d.copy(bookmarks = mapOf("0/$day" to second)).resumePosition(day))
    }

    @Test fun rainIsOneTaskOnlyAndUndoCannotClobberLaterEdits() {
        val j = Job("窗景", 30, day, kind=1, detail="三种构图", cost=85)
        val second = j.copy(key="other")
        val b = Visit(0, day, 0, false, "测试", 200,20,"昵称")
        val d = Life(jobs=listOf(j,second), visits=listOf(b))
        val result = d.branch(j,1)
        assertEquals(30, d.todayJob(day)!!.minutes)
        assertEquals(15, result.todayJob(day)!!.minutes)
        assertEquals(0, result.todayJob(day)!!.cost)
        assertEquals("记录雨天窗外的倒影", result.homeSummary(day).title)
        assertEquals(7, chapters(result,day).first { it.task?.key == j.key }.scene)
        assertEquals(second, result.jobs.last())
        assertEquals(listOf(b), result.visits)
        assertEquals(d, result.undoChange(j.key))
        val edited = result.copy(jobs = listOf(result.jobs.first().copy(minutes=40),second))
        assertEquals(edited, edited.undoChange(j.key))
        assertEquals(d, d.branch(j, 2).undoChange(j.key))
    }

    @Test fun oneFollowUpPerReviewWithExplicitConflictHandling() {
        val r = Journal("投入","无","拍窗景","仍好奇",day, career=0)
        val initial = Life().applyReview(r,true,day.plusDays(1))
        val moved = initial.jobs.single().copy(minutes=47, cost=16, day=day.plusDays(2))
        val d = initial.copy(jobs = listOf(moved))
        val changed = r.copy(next="拍夜景")
        val kept = d.applyReview(changed,false,day.plusDays(1))
        assertEquals(moved, kept.jobs.single())
        assertEquals("拍夜景", kept.reviews.single().next)
        val updated = kept.applyReview(changed,true,day.plusDays(1))
        assertEquals(moved.copy(title="拍夜景", detail="拍夜景"), updated.jobs.single())
        assertEquals(updated, updated.applyReview(changed,true,day.plusDays(1)))
        val done = updated.complete(moved.key, day)
        assertEquals(done.jobs, done.applyReview(r,true,day.plusDays(1)).jobs)
        assertTrue(done.copy(wish = Wish(career=1)).careerReviews.isEmpty())
    }

    @Test fun separateCareerDraftsAndBudgets() {
        val photo = plan.copy(hours=2.0,money=0)
        val first = CareerDraft(photo, listOf(Message("只用两小时", true)))
        val start = Life(wish=plan, draft=photo, messages=first.messages,
            jobs=schedule(plan,emptyList(),day))
        val coffee = CareerDraft(plan.copy(career=1), listOf(Message("一杯咖啡")))
        val changed = start.withDraft(coffee)
        assertEquals(first, changed.drafts[0])
        assertEquals(first, changed.withDraft(changed.drafts.getValue(0)).conversation)
        val all = schedule(coffee.wish,start.jobs,day)
        assertEquals(start.jobs, all.filter { it.career == 0 })
        assertEquals(4, all.count { it.career==1 })
        assertEquals(1, all.count { it.career==1 && it.kind==1 })
        assertEquals(0, all.count { it.career==1 && it.state==1 })
    }

    @Test fun chosenPhotoSeedsOnlyItsTaskAndNeverCompletesIt() {
        val j = Job("三种用光", 30, day)
        val saved = Life(jobs = listOf(j), photos = mapOf(j.key to 1))
        assertTrue(saved.photoNote(j).contains("侧光"))
        assertEquals("", saved.photoNote(j.copy(key = "other")))
        assertEquals(0,saved.finished)
        assertTrue(saved.withoutTask(j).photos.isEmpty())
    }

    @Test fun spokenCommandsAreExactAndHarmless() {
        assertEquals(SpokenAction.FORWARD, spokenAction("下一幕。"))
        assertEquals(SpokenAction.BACK, spokenAction("上一幕"))
        assertEquals(SpokenAction.STOP, spokenAction("停止朗读"))
        assertEquals(SpokenAction.REPEAT, spokenAction("重播！"))
        assertEquals(SpokenAction.PLAN, spokenAction("返回计划"))
        assertNull(spokenAction("不要下一幕"))
        assertNull(spokenAction("确认支付"))
        assertNull(spokenAction("提交预约"))
    }

    @Test fun postMetadataIsASnapshotOfACompletedExperience() {
        val j = Job("用光", 30, day)
        val v = Visit(0,day,0,false,"测试",200,20,"签",status=1)
        val d = Life(jobs=listOf(j),visits=listOf(v))
        assertTrue(d.postSources().single().demo)
        val done = d.complete(j.key,day)
        val source = done.postSources().first()
        assertEquals(30,source.minutes)
        val p = Post("测试","标题","正文","每日小事",career=source.career,
            actualMinutes=22,plannedMinutes=source.minutes)
        assertEquals("摄影师 · 自报 22 分钟 · 计划 30 分钟", p.caption())
        assertEquals(p.caption(),done.copy(posts=listOf(p),wish=Wish(career=1)).posts.single().caption())
        assertTrue(p.copy(simulated=true).caption().contains("模拟体验"))
        assertTrue(examples.all { it.sample && it.caption().isNotBlank() })
    }
}
