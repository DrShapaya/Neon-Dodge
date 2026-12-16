package android.view; public class View  { android.content.Context ctx;public View(android.content.Context c){ctx=c;}
public android.content.Context getContext(){return ctx;}
public android.content.res.Resources getResources(){return null;}
public void setFocusable(boolean b){} public void setKeepScreenOn(boolean b){} public void invalidate(){}
protected void onSizeChanged(int w,int h,int x,int y){} protected void onDraw(android.graphics.Canvas c){} }