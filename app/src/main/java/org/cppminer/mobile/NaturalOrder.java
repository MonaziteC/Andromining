package org.cppminer.mobile;

/** Locale-independent natural ordering of version components. */
final class NaturalOrder {
    private NaturalOrder(){}
    private static boolean digit(char c){return c>='0'&&c<='9';}
    static int compare(String a,String b){
        int i=0,j=0,tie=0;
        while(i<a.length()&&j<b.length()){
            char x=a.charAt(i),y=b.charAt(j);
            if(digit(x)&&digit(y)){
                int ie=i,je=j;
                while(ie<a.length()&&digit(a.charAt(ie)))ie++;
                while(je<b.length()&&digit(b.charAt(je)))je++;
                int is=i,js=j;
                while(is<ie&&a.charAt(is)=='0')is++;
                while(js<je&&b.charAt(js)=='0')js++;
                int n=Integer.compare(ie-is,je-js);if(n!=0)return n;
                for(int k=0;k<ie-is;k++){n=Character.compare(a.charAt(is+k),b.charAt(js+k));if(n!=0)return n;}
                if(tie==0)tie=Integer.compare(ie-i,je-j);
                i=ie;j=je;continue;
            }
            int c=Character.compare(Character.toLowerCase(x),Character.toLowerCase(y));
            if(c!=0)return c;
            if(tie==0)tie=Character.compare(x,y);
            i++;j++;
        }
        int n=Integer.compare(a.length()-i,b.length()-j);
        return n!=0?n:tie;
    }
}
