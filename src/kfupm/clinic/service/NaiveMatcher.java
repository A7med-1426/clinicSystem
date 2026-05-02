package kfupm.clinic.service;

public class NaiveMatcher implements StringMatcher {

    @Override
    public boolean contains(String text, String pattern) {
        if (text == null || pattern == null) return false;

        text = text.toLowerCase();
        pattern = pattern.toLowerCase();

        int n = text.length();
        int m = pattern.length();

        for (int i = 0; i <= n - m; i++) {
            int j = 0;

            while (j < m && text.charAt(i + j) == pattern.charAt(j)) {
                j++;
            }

            if (j == m) return true;
        }

        return false;
    }
}