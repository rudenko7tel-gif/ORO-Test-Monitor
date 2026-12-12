package com.oro.testmonitor.demo;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import com.oro.testmonitor.ActivityMonitor;
import com.oro.testmonitor.MonitorOverlay;

public final class MainActivity extends Activity {
    private ActivityMonitor monitor;
    private MonitorOverlay overlay;
    private Switch pro;
    private TextView result;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding=(int)(24*getResources().getDisplayMetrics().density);
        layout.setPadding(padding,padding,padding,padding);
        ScrollView scroll=new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
        TextView heading=new TextView(this);
        heading.setText(R.string.demo_heading);
        heading.setTextSize(20);
        layout.addView(heading);
        pro=new Switch(this);
        pro.setText(R.string.demo_pro);
        pro.setChecked(getPreferences(0).getBoolean("demo_pro",false));
        layout.addView(pro);
        pro.setOnCheckedChangeListener((v,checked)->getPreferences(0).edit().putBoolean("demo_pro",checked).apply());
        EditText input=new EditText(this);
        input.setHint(R.string.demo_hint);
        layout.addView(input);
        result=new TextView(this);
        layout.addView(result);
        Button save=new Button(this);
        save.setText(R.string.demo_save);
        save.setOnClickListener(v->{
            result.setText(input.getText().toString());
            monitor.functionUsed("Save note");
        });
        layout.addView(save);
        Button clear=new Button(this);
        clear.setText(R.string.demo_clear);
        clear.setOnClickListener(v->{
            input.setText("");result.setText("");monitor.functionUsed("Clear note");
        });
        layout.addView(clear);
        Button dialog=new Button(this);
        dialog.setText(R.string.demo_dialog);
        dialog.setOnClickListener(v->openDialog());
        layout.addView(dialog);
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                if(monitor!=null && input.hasFocus() && count>0){
                    monitor.onUserInteraction(); monitor.functionUsed("Edit note");
                }
            }
            public void afterTextChanged(android.text.Editable e){}
        });
        overlay=new MonitorOverlay(this,this::functionLabel);
        Button about=new Button(this);
        about.setText(R.string.demo_about);
        overlay.attachLongPress(about); // длительное удержание «О приложении» открывает окно наград
        layout.addView(about);
        monitor=new ActivityMonitor(this,overlay,()->pro.isChecked()?ActivityMonitor.Edition.PRO:ActivityMonitor.Edition.FREE);
    }
    private String functionLabel(String key) {
        switch(key) {
            case "Save note": return getString(R.string.demo_fn_save);
            case "Clear note": return getString(R.string.demo_fn_clear);
            case "Edit note": return getString(R.string.demo_fn_edit);
            case "Choose option": return getString(R.string.demo_fn_choose);
            case "Open dialog": return getString(R.string.demo_fn_dialog);
            default: return key;
        }
    }
    private void openDialog(){
        AlertDialog d=new AlertDialog.Builder(this).setTitle(R.string.demo_dialog_title)
            .setSingleChoiceItems(new String[]{getString(R.string.demo_option_a),getString(R.string.demo_option_b)},0,(di,i)->{
                monitor.onDialogInteraction((AlertDialog)di); monitor.functionUsed("Choose option");
            }).setPositiveButton(R.string.demo_close,null).create();
        d.setOnDismissListener(di->monitor.unregisterDialog(d));
        monitor.registerDialog(d);
        d.show();
        monitor.functionUsed("Open dialog");
    }
    @Override protected void onResume(){super.onResume();if(monitor!=null)monitor.onResume();}
    @Override protected void onPause(){if(monitor!=null)monitor.onPause();super.onPause();}
    @Override protected void onDestroy(){if(monitor!=null)monitor.onDestroy();if(overlay!=null)overlay.dispose();super.onDestroy();}
    @Override public void onUserInteraction(){super.onUserInteraction();if(monitor!=null)monitor.onUserInteraction();}
}
