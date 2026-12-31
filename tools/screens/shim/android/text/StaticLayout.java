/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.text;

public class StaticLayout extends Layout {
    public static final class Builder {
        private final StaticLayout l = new StaticLayout();
        private String text;
        private int most = Integer.MAX_VALUE;
        private boolean dots;

        public static Builder obtain(CharSequence s, int from, int to, TextPaint p, int width) {
            Builder b = new Builder();
            b.text = s.subSequence(from, to).toString();
            b.l.paint = p;
            b.l.width = width;
            return b;
        }

        public Builder setAlignment(Alignment a) {
            l.way = a;
            return this;
        }

        public Builder setMaxLines(int n) {
            most = n;
            return this;
        }

        public Builder setEllipsize(TextUtils.TruncateAt t) {
            dots = t != null;
            return this;
        }

        public Builder setIncludePad(boolean on) {
            l.pad = on;
            return this;
        }

        public Builder setLineSpacing(float add, float times) {
            l.add = add;
            l.times = times;
            return this;
        }

        public StaticLayout build() {
            l.lines = android.widget.TextView.split(text, l.paint, l.width, most, dots);
            return l;
        }
    }
}
