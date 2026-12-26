package de.robv.android.xposed;
public class XC_MethodHook {
 public static class MethodHookParam {
  public Object[] args; public Object thisObject; public boolean set; public Object result;
  public Object getResult() {return result;}
  public boolean hasThrowable() {return false;}
  public void setResult(Object r) {result=r;set=true;}
 }
 public class Unhook {}
 protected void beforeHookedMethod(MethodHookParam p) throws Throwable {}
 protected void afterHookedMethod(MethodHookParam p) throws Throwable {}
}
