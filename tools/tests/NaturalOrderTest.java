package org.cppminer.mobile;
import java.util.*;
public final class NaturalOrderTest {
    public static void main(String[] args){
        List<String> actual=new ArrayList<>(Arrays.asList("f10","f2","f20","f8","f11","f1","f9","f19","f100","f99"));
        actual.sort(NaturalOrder::compare);
        if(!actual.equals(Arrays.asList("f1","f2","f8","f9","f10","f11","f19","f20","f99","f100")))throw new AssertionError(actual);
        if(NaturalOrder.compare("6.5.0-f22","6.5.0-f100")>=0||NaturalOrder.compare("preview9","preview10")>=0||NaturalOrder.compare("f9999999999999999999","f10000000000000000000")>=0)throw new AssertionError("numeric comparison");
        if(NaturalOrder.compare("f9","f09")>=0||NaturalOrder.compare("f117","f117-hvxfold8")>=0)throw new AssertionError("tie/suffix");
        System.out.println("NaturalOrder PASS");
    }
}
