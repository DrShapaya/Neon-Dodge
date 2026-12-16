package android.graphics; public class Paint  { public Paint(){}
public Paint(int a){}
public void clearShadowLayer(){}
public void getTextPath(java.lang.String a,int b,int c,float d,float e,android.graphics.Path f){}
public float measureText(java.lang.String a){return a.length()*15f;}
public void setAlpha(int a){alpha=a;}
public void setColor(int a){color=a; alpha=a>>>24;}
public android.graphics.ColorFilter setColorFilter(android.graphics.ColorFilter a){return null;}
public void setFontFeatureSettings(java.lang.String a){}
public void setLetterSpacing(float a){}
public android.graphics.Shader setShader(android.graphics.Shader a){return null;}
public void setShadowLayer(float a,float b,float c,int d){}
public void setStrokeCap(android.graphics.Paint.Cap a){}
public void setStrokeJoin(android.graphics.Paint.Join a){}
public void setStrokeWidth(float a){width=a;}
public void setStyle(android.graphics.Paint.Style a){style=a;}
public void setTextAlign(android.graphics.Paint.Align a){}
public void setTextSize(float a){}
public android.graphics.Typeface setTypeface(android.graphics.Typeface a){return null;}
public enum Align{CENTER,LEFT,RIGHT} public enum Style {FILL,STROKE} public enum Cap{BUTT,ROUND} public enum Join{MITER,ROUND} public int alpha,color; public float width; public Style style; }