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
        heading.setText("ORO Test Monitor — demo\nLocal activity summary. No purchases or analytics.");
        heading.setTextSize(20);
        layout.addView(heading);
        pro=new Switch(this);
        pro.setText("Simulate PRO (demo only)");
        pro.setChecked(getPreferences(0).getBoolean("demo_pro",false));
        layout.addView(pro);
        pro.setOnCheckedChangeListener((v,checked)->getPreferences(0).edit().putBoolean("demo_pro",checked).apply());
        EditText input=new EditText(this);
        input.setHint("Type a note");
        layout.addView(input);
        result=new TextView(this);
        layout.addView(result);
        Button save=new Button(this);
        save.setText("Save note in memory");
        save.setOnClickListener(v->{
            result.setText(input.getText().toString());
            monitor.functionUsed("Save note");
        });
        layout.addView(save);
        Button clear=new Button(this);
        clear.setText("Clear note");
        clear.setOnClickListener(v->{
            input.setText("");result.setText("");monitor.functionUsed("Clear note");
        });
        layout.addView(clear);
        Button dialog=new Button(this);
        dialog.setText("Open internal dialog");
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
        overlay=new MonitorOverlay(this,key->key);
        monitor=new ActivityMonitor(this,overlay,()->pro.isChecked()?ActivityMonitor.Edition.PRO:ActivityMonitor.Edition.FREE);
    }
    private void openDialog(){
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Internal dialog")
            .setSingleChoiceItems(new String[]{"Option A","Option B"},0,(di,i)->{
                monitor.onDialogInteraction((AlertDialog)di); monitor.functionUsed("Choose option");
            }).setPositiveButton("Close",null).create();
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
