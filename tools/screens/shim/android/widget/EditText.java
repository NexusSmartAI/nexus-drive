/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.text.Editable;

public class EditText extends TextView {
    public EditText(Context c) {
        super(c);
        setGravity(android.view.Gravity.CENTER_VERTICAL);
    }

    @Override
    public Editable getText() {
        String s = super.getText().toString();
        return (Editable) java.lang.reflect.Proxy.newProxyInstance(Editable.class.getClassLoader(), new Class<?>[]{Editable.class},
                (p, m, a) -> String.class.getMethod(m.getName(), m.getParameterTypes()).invoke(s, a));
    }
}
