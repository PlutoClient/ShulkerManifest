package dev.plutoclient.shulkermanifest;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import static dev.plutoclient.shulkermanifest.Core.*;

public final class Tool extends Panel {
    static final String SAMPLE="Item,Total,Missing,Available,Stack\nStone,4100,4040,120,64\nOak Sign,90,87,10,16\nWater Bucket,5,5,0,1";
    static final String[] MODES={"Shortfall","Missing","Total"};
    String source=SAMPLE;
    boolean demo=true;
    int mode,tripSize=5;
    Plan plan;
    BitSet done=new BitSet();
    final List<Integer> owners=new ArrayList<>();
    public Tool() { super("Drop CSV/TXT, or type Item,Total[,Stack]   /   Enter a number alone for boxes per trip","Stone,1729,64"); }
    @Override void controls() {
        action("Add",5,this::enter);
        action("Mode",5,()->replace(source,(mode+1)%3,tripSize,demo));
        action("Inventory",5,this::inventory);
        action("Save plan",5,this::savePlan);
        action("Slots CSV",5,this::slots);
    }
    @Override void start() { replace(SAMPLE,0,5,true); }
    void replace(String text,int m,int trips,boolean sample) {
        Plan next=plan(parse(text),m,trips);
        plan=next; source=text; mode=m; tripSize=trips; demo=sample;
        done.clear(); scroll=0; refresh();
    }
    @Override void enter() {
        String s=input();
        if(s.matches("\\d+")) { replace(source,mode,Integer.parseInt(s),demo); return; }
        var fields=cells(s);
        require(fields.size()==2 || fields.size()==3,"Enter material,count or material,count,stack");
        String name=fields.getFirst();
        require(!name.startsWith("#") && !name.contains("|") && !name.isBlank(),"Invalid name.");
        StringBuilder data=new StringBuilder("Item,Total,Missing,Available,Stack\n");
        if(!demo) for(Item i:parse(source)) if(!i.name().equals(name))
            data.append(line(i.name(),i.total(),i.missing(),i.available(),i.stack()));
        int n=number(fields.get(1));
        data.append(line(name,n,n,0,fields.size()==3?number(fields.get(2)):64));
        replace(data.toString(),mode,tripSize,false);
        input("");
    }
    String line(String name,int n,int missing,int available,int stack) {
        return "\""+name.replace("\"","\"\"")+"\","+n+","+missing+","+available+","+stack+"\n";
    }
    void inventory() {
        require(client.player!=null,"Join a world first.");
        var counts=new HashMap<String,Integer>();
        var limits=new HashMap<String,Integer>();
        for(var s:client.player.getInventory().main) if(!s.isEmpty()) {
            var keys=new HashSet<String>();
            keys.add(s.getItem().getName().getString());
            keys.add(Registries.ITEM.getId(s.getItem()).toString());
            for(String key:keys) {
                counts.merge(key,s.getCount(),Integer::sum);
                limits.put(key,Math.min(64,s.getMaxCount()));
            }
        }
        var data=new StringBuilder("Item,Total,Missing,Available,Stack\n");
        for(Item i:parse(source)) data.append(line(i.name(),i.total(),i.missing(),
                counts.getOrDefault(i.name(),0),limits.getOrDefault(i.name(),i.stack())));
        replace(data.toString(),0,tripSize,demo);
        info("Recounted main inventory by exact name or ID. Nested boxes are excluded.");
    }
    void refresh() {
        lines.clear(); owners.clear();
        summary=(demo?"Demo  /  ":"")+MODES[mode]+"   "+plan.items()+" items   "+plan.stacks()+" slots   "
            +done.cardinality()+"/"+plan.boxes().size()+" packed   "+tripSize+"/trip";
        for(int i=0;i<plan.boxes().size();i++) {
            var slots=plan.boxes().get(i);
            owners.add(i);
            lines.add((done.get(i)?"[x] ":"[ ] ")+"Trip "+plan.trip(i)+"   /   Box "+(i+1)+"   /   "+slots.size()+" slots");
            for(int j=0;j<slots.size();) {
                int k=j+1;
                var a=slots.get(j);
                while(k<slots.size() && a.equals(slots.get(k))) k++;
                lines.add("   "+(j+1)+(k==j+1?"":"-"+k)+"    "+a.name()+"   "+(k-j)+" x "+a.quantity());
                owners.add(i);
                j=k;
            }
        }
        info("Click a box to check it. Save before edits, imports or mode changes.");
    }
    @Override int rowColor(int i) { return done.get(owners.get(i))?0xff82d8ac:lines.get(i).startsWith("[")?ACCENT:INK; }
    @Override void onRow(int i) { done.flip(owners.get(i)); refresh(); }
    void savePlan() {
        String text="#SM1 "+mode+" "+tripSize+" "+done.stream().mapToObj(Integer::toString)
                .collect(java.util.stream.Collectors.joining(","))+"\n"+source;
        save(timed("manifest","txt"),()->text.getBytes(StandardCharsets.UTF_8));
    }
    void slots() {
        Plan p=plan;
        BitSet marked=(BitSet)done.clone();
        save(timed("slots","csv"),()->{
            var b=new StringBuilder(csv("Trip","Box","Slot","Item","Count","Packed"));
            for(int i=0;i<p.boxes().size();i++) {
                int slot=0;
                for(Slot s:p.boxes().get(i)) b.append(csv(p.trip(i),i+1,++slot,s.name(),s.quantity(),marked.get(i)));
            }
            return b.toString().getBytes(StandardCharsets.UTF_8);
        });
    }
    @Override void dropped(List<Path> paths) {
        job("Reading list",()->readSmall(paths.getFirst()),s->{
            if(!s.startsWith("#SM1 ")) {replace(s,mode,tripSize,false);return;}
            int newline=s.indexOf('\n');
            require(newline>0,"Invalid plan.");
            var meta=s.substring(0,newline).strip().split(" ");
            String data=s.substring(newline+1);
            int m=Integer.parseInt(meta[1]),n=Integer.parseInt(meta[2]);
            int size=plan(parse(data),m,n).boxes().size();
            BitSet checks=new BitSet();
            if(meta.length>3) for(String v:meta[3].split(",")) {
                int i=number(v);
                require(i<size,"Invalid saved checkmark.");
                checks.set(i);
            }
            replace(data,m,n,false);
            done=checks; refresh();
        });
    }
}
