package android.graphics; public class Path  { public Path(){}
public void addRoundRect(android.graphics.RectF a,float b,float c,android.graphics.Path.Direction d){}
public void close(){}
public void cubicTo(float a,float b,float c,float d,float e,float f){}
public void lineTo(float a,float b){}
public void moveTo(float a,float b){}
public boolean op(android.graphics.Path a,android.graphics.Path b,android.graphics.Path.Op c){return true;}
public void quadTo(float a,float b,float c,float d){}
public void reset(){}
public enum Op{UNION} public enum Direction{CW} }