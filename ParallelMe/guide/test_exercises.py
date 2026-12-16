"""Run with python guide/test_exercises.py, optionally with PM_LIVE_TESTS=1."""
import json
import os
import unittest
from urllib.request import Request, urlopen

import exercises


def request(career, text, previous=()):
    return {
        "wish": {"career": career, "known": ["career"] if career < 3 else []},
        "turns": list(previous) + [{"mine": True, "text": text}],
        "guide": 0,
    }


class Exercises(unittest.TestCase):
    def test_available_directions(self):
        for career, source in enumerate(exercises.CARDS):
            payload = request(career, "想了解")
            _, _, schema, cards = exercises.recommend(payload)
            self.assertEqual(len(cards), len(source))
            for item in cards:
                for focus in schema["properties"]["focus"]["enum"]:
                    reply = exercises.render(payload, cards, {"exercise": item, "focus": focus})
                    self.assertIn(cards[item][2], reply)
                    self.assertLess(len(reply), 120)

    def test_previous_exercises_omitted(self):
        for career in range(3):
            turns = []
            for _ in range(6):
                payload = request(career, "再来一个", turns)
                _, _, _, cards = exercises.recommend(payload)
                self.assertEqual(6 - len(turns), len(cards))
                turns.append({"mine": False, "text": next(iter(cards.values()))[2]})

    def test_unknown_direction(self):
        _, _, _, cards = exercises.recommend(request(3, "我还没想好"))
        self.assertEqual(set(cards), {"兴趣线索", "职业初选", "在家尝试"})

    def test_rejects_unknown_choice(self):
        payload = request(2, "不想露脸")
        _, _, _, cards = exercises.recommend(payload)
        with self.assertRaises(KeyError):
            exercises.render(payload, cards, {"exercise":"改动日程", "focus":"练习技巧"})

    @unittest.skipUnless(os.getenv("PM_LIVE_TESTS") == "1", "Requires the local Qwen kit")
    def test_live_switch_and_follow_up(self):
        history = []
        for career, text, expected in (
            (0, "我想试试摄影师，手里只有手机", "正上方"),
            (0, "能不能再试一种练习", None),
            (1, "我想改成咖啡师，想学拉花", "奶缸口|同一图案"),
            (2, "想做内容创作者，试试写标题", "写两个标题"),
            (2, "这次想试试配音", "旁白"),
        ):
            payload = request(career, text, history)
            req = Request("http://127.0.0.1:8787/guide", data=json.dumps(payload).encode(),
                          headers={"Content-Type": "application/json"})
            with urlopen(req, timeout=20) as response:
                result = json.load(response)
            self.assertEqual({}, result["fields"])
            reply = result["reply"]
            if expected:
                self.assertRegex(reply, expected)
            else:
                self.assertNotIn("正上方", reply)
            history = payload["turns"] + [{"mine": False, "text": reply}]


if __name__ == "__main__":
    unittest.main()
