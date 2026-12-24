package com.bijit.keytiles;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import android.provider.Settings;
import android.view.View; import android.view.inputmethod.InputMethodManager; import android.widget.*;
public class Setup extends Activity {
 protected void onCreate(Bundle b){super.onCreate(b);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(40,60,40,40);
  TextView t=new TextView(this);t.setTextSize(16);t.setText("KeyTiles has no internet permission, so what you type cannot be sent anywhere by it.\n\nAndroid will warn that a keyboard can collect what you type. It says this for every new keyboard.\n");l.addView(t);
  add(l,"1. Turn KeyTiles on",new View.OnClickListener(){public void onClick(View v){startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));}});
  add(l,"2. Choose KeyTiles",new View.OnClickListener(){public void onClick(View v){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();}});
  EditText e=new EditText(this);e.setHint("3. Type here, then tap ♪");l.addView(e);setContentView(l);}
 void add(LinearLayout l,String s,View.OnClickListener c){Button x=new Button(this);x.setText(s);x.setAllCaps(false);x.setOnClickListener(c);l.addView(x);}
}
