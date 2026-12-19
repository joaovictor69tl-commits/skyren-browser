import unittest

from check_format_only import equivalent


class FormattingGuardTests(unittest.TestCase):
    def test_indentation(self):
        self.assertTrue(equivalent("fun f() {\n    val x = 1\n}", "fun f(){\nval x=1\n}"))

    def test_import_order(self):
        before = "package p\nimport z.Last\nimport a.First\nfun f() = Unit\n"
        after = "package p\nimport a.First\nimport z.Last\nfun f() = Unit\n"
        self.assertTrue(equivalent(before, after))

    def test_trailing_comma(self):
        self.assertTrue(equivalent("call(a, b,)", "call(a, b)"))

    def test_string_change_fails(self):
        self.assertFalse(equivalent('val s = "same"', 'val s = "changed"'))

    def test_identifier_and_operator_change_fails(self):
        self.assertFalse(equivalent("val sum = a + b", "val result = a - b"))


if __name__ == "__main__":
    unittest.main()
