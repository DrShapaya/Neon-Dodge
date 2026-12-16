package android.graphics; public class Color  { public static int alpha(int a){return a>>>24;}
public static int argb(int a,int b,int c,int d){return (a<<24)|(b<<16)|(c<<8)|d;}
public int blue(int a){return 0;}
public int green(int a){return 0;}
public int red(int a){return 0;}
 }