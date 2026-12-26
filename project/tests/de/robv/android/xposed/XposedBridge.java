package de.robv.android.xposed;
import java.lang.reflect.Member;
import java.util.*;
public class XposedBridge {
 public static Map<String,XC_MethodHook> map=new LinkedHashMap<>();
 public static void log(String s){System.out.println(s);}
 public static XC_MethodHook.Unhook hookMethod(Member m,XC_MethodHook cb){
  String k=m.getDeclaringClass().getName()+"."+m.getName();
  if(map.put(k,cb)!=null) throw new AssertionError("duplicate "+k);
  return null;
 }
 public static XC_MethodHook.MethodHookParam simulate(String key,Object old,Object... args)throws Throwable{
  XC_MethodHook callback=map.get(key);
  if(callback==null)throw new AssertionError(key);
  XC_MethodHook.MethodHookParam p=new XC_MethodHook.MethodHookParam();p.result=old;p.args=args;
  callback.beforeHookedMethod(p);callback.afterHookedMethod(p);return p;
 }
}
