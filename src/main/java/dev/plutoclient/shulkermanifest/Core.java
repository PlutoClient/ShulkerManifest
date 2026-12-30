package dev.plutoclient.shulkermanifest;

import java.util.*;

final class Core {
    record Item(String name,int total,int missing,int available,int stack) {}
    record Slot(String name,int quantity) {}
    record Plan(List<List<Slot>> boxes,long items,int stacks,int perTrip) {
        int trip(int i) { return 1+i/perTrip; }
    }
    static int number(String s) {
        if(!s.matches("(?:\\d+|\\d{1,3}(?:,\\d{3})+)")) throw new IllegalArgumentException("Invalid quantity "+s);
        int n=Integer.parseInt(s.replace(",",""));
        if(n>10000000) throw new IllegalArgumentException("Quantity too large.");
        return n;
    }
    static List<String> cells(String line) {
        if(line.contains("|") || line.contains("\t"))
            return Arrays.stream(line.replaceAll("^\\||\\|$","").split("[|\\t]",-1)).map(String::strip).toList();
        var out=new ArrayList<String>();
        var part=new StringBuilder();
        boolean quoted=false;
        for(int i=0;i<line.length();i++) {
            char c=line.charAt(i);
            if(c=='"') {
                if(quoted && i+1<line.length() && line.charAt(i+1)=='"') {part.append(c); i++;}
                else quoted=!quoted;
            } else if(c==',' && !quoted) { out.add(part.toString().strip()); part.setLength(0); }
            else part.append(c);
        }
        if(quoted) throw new IllegalArgumentException("Unterminated quote");
        out.add(part.toString().strip());
        return out;
    }
    static int column(List<String> row,List<String> header,String key,int fallback) {
        int i=header.indexOf(key);
        return i<0?fallback:number(row.get(i));
    }
    static List<Item> parse(String text) {
        var result=new ArrayList<Item>();
        var names=new HashSet<String>();
        List<String> header=null;
        for(String raw:text.replace("\ufeff","").lines().toList()) {
            String s=raw.strip();
            if(s.isEmpty() || s.startsWith("#") || s.matches("[+=:| -]+") ||
                s.toLowerCase(Locale.ROOT).startsWith("material list for")) continue;
            var row=cells(s);
            var labels=row.stream().map(c->c.toLowerCase(Locale.ROOT)).toList();
            if(List.of("name","item","material").contains(labels.getFirst()) &&
                (labels.contains("total") || labels.contains("missing"))) { header=labels; continue; }
            var keys=header!=null?header:row.size()==4?List.of("item","total","missing","available"):List.of("item","total");
            if(row.size()!=keys.size()) throw new IllegalArgumentException("Check columns for "+row.getFirst());
            String name=row.getFirst();
            int missing=column(row,keys,"missing",-1);
            int total=column(row,keys,"total",missing);
            if(missing<0) missing=total;
            int stack=column(row,keys,"stack",64);
            if(name.isBlank() || name.length()>120 || !names.add(name) || names.size()>500)
                throw new IllegalArgumentException("Use up to 500 distinct item names.");
            if(stack<1 || stack>64 || missing>total) throw new IllegalArgumentException("Invalid stack or missing count.");
            result.add(new Item(name,total,missing,column(row,keys,"available",0),stack));
        }
        if(result.isEmpty()) throw new IllegalArgumentException("Drop a material list or enter item,count.");
        return List.copyOf(result);
    }
    static Plan plan(List<Item> items,int mode,int perTrip) {
        if(perTrip<1 || perTrip>36) throw new IllegalArgumentException("Use 1-36 boxes per trip.");
        List<List<Slot>> boxes=new ArrayList<>();
        long count=0;
        int stacks=0;
        for(Item item:items) {
            int n=switch(mode) {
                case 0 -> Math.max(0,item.missing-item.available);
                case 1 -> item.missing;
                case 2 -> item.total;
                default -> throw new IllegalArgumentException("Unknown mode.");
            };
            count+=n;
            if(stacks+(n+item.stack-1)/item.stack>27000) throw new IllegalArgumentException("Split this into smaller builds.");
            while(n>0) {
                if(stacks%27==0) boxes.add(new ArrayList<>());
                boxes.getLast().add(new Slot(item.name,Math.min(n,item.stack)));
                stacks++;
                n-=item.stack;
            }
        }
        return new Plan(boxes,count,stacks,perTrip);
    }
}
