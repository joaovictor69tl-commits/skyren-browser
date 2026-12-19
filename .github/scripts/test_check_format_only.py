import unittest

from check_format_only import equivalent


class FormattingGuardTests(unittest.TestCase):
    def test_indentation_and_whitespace_pass(self):
        self.assertTrue(equivalent("fun f() {\n    val x = 1\n}", "fun f(){\nval x=1\n}"))

    def test_import_order_passes(self):
        before = "package p\nimport z.Last\nimport a.First\nfun f() = Unit\n"
        after = "package p\nimport a.First\nimport z.Last\nfun f() = Unit\n"
        self.assertTrue(equivalent(before, after))

    def test_trailing_comma_passes(self):
        self.assertTrue(equivalent("call(a, b,)", "call(a, b)"))
        self.assertTrue(equivalent("call(a, // retained\n)", "call(a // retained\n)"))

    def test_generic_trailing_comma_passes(self):
        self.assertTrue(equivalent("val x: Box<A,> = value", "val x: Box<A> = value"))

    def test_string_content_change_fails(self):
        self.assertFalse(equivalent('val s = "same"', 'val s = "changed"'))

    def test_comment_content_change_fails(self):
        self.assertFalse(equivalent("val x = 1 // same", "val x = 1 // changed"))

    def test_identifier_change_fails(self):
        self.assertFalse(equivalent("val sum = a + b", "val result = a + b"))

    def test_operator_change_fails(self):
        self.assertFalse(equivalent("val sum = a + b", "val sum = a - b"))

    def test_import_addition_or_removal_fails(self):
        self.assertFalse(equivalent("import a.First\nfun f() = Unit", "fun f() = Unit"))


if __name__ == "__main__":
    unittest.main()
