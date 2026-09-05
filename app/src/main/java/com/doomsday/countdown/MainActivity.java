package com.doomsday.countdown;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 80, 48, 80);
        root.setBackgroundColor(Color.rgb(9, 11, 10));

        TextView title = new TextView(this);
        title.setText("DOOMSDAY\nCOUNTDOWN");
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        
        TextView hint = new TextView(this);
        hint.setText(getString(R.string.hint));
        hint.setGravity(Gravity.CENTER);
        hint.setTextColor(Color.rgb(190, 200, 188));
        hint.setTextSize(16);
        hint.setPadding(0, 30, 0, 48);

        Button button = new Button(this);
        button.setText(getString(R.string.set_wallpaper));
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setOnClickListener(v -> openWallpaperPreview());

        root.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(hint, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(button, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private void openWallpaperPreview() {
        Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        intent.putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, DoomsdayWallpaperService.class)
        );
        startActivity(intent);
    }
}
