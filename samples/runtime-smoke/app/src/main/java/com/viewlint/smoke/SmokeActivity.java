package com.viewlint.smoke;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public final class SmokeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView label = new TextView(this);
        label.setId(R.id.smoke_label);
        label.setText("ViewLint runtime smoke passed");
        label.setTextSize(22f);
        label.setGravity(Gravity.CENTER);
        label.setContentDescription("ViewLint runtime smoke passed");
        setContentView(label);
    }
}
