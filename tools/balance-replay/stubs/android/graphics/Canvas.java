package android.graphics; public class Canvas  { public Canvas(android.graphics.Bitmap a){}
public boolean clipPath(android.graphics.Path a){return true;}
public boolean clipRect(float a,float b,float c,float d){return true;}
public void drawArc(android.graphics.RectF a,float b,float c,boolean d,android.graphics.Paint e){}
public void drawBitmap(android.graphics.Bitmap a,android.graphics.Rect b,android.graphics.RectF c,android.graphics.Paint d){}
public void drawCircle(float a,float b,float c,android.graphics.Paint d){}
public void drawLine(float a,float b,float c,float d,android.graphics.Paint e){}
public void drawOval(android.graphics.RectF a,android.graphics.Paint b){}
public void drawPath(android.graphics.Path a,android.graphics.Paint b){}
public void drawRect(float a,float b,float c,float d,android.graphics.Paint e){}
public void drawRoundRect(float a,float b,float c,float d,float e,float f,android.graphics.Paint g){}
public void drawRoundRect(android.graphics.RectF a,float b,float c,android.graphics.Paint d){}
public void drawText(java.lang.String a,float b,float c,android.graphics.Paint d){}
public void restore(){}
public void restoreToCount(int a){}
public void rotate(float a){}
public void rotate(float a,float b,float c){}
public int save(){return 0;}
public int saveLayerAlpha(float a,float b,float c,float d,int e){return 0;}
public void scale(float a,float b){}
public void scale(float a,float b,float c,float d){}
public void skew(float a,float b){}
public void translate(float a,float b){}
public Canvas(){} }
