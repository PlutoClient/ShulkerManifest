package dev.plutoclient.shulkermanifest;

import static dev.plutoclient.shulkermanifest.Core.*;

public class Checks {
    public static void main(String[] args) {
        var rows=parse("| Item | Total | Missing | Available |\n| Oak | 2,000 | 1,530 | 40 |");
        assert plan(rows,0,2).items()==1490;
        assert plan(rows,1,2).items()==1530;
        assert plan(rows,2,2).items()==2000;
        var boxes=plan(parse("Stone,3457"),0,2);
        assert boxes.boxes().size()==3 && boxes.trip(2)==2 && boxes.boxes().getLast().getFirst().quantity()==1;
        assert parse("\"Item, name\",10").getFirst().name().equals("Item, name");
        for(int cap=1;cap<=64;cap++) {
            var p=plan(parse("Item,Total,Stack\nBlock,2049,"+cap),2,3);
            assert p.boxes().stream().allMatch(b->b.size()<=27);
            assert p.boxes().stream().flatMap(java.util.List::stream).mapToInt(Slot::quantity).sum()==2049;
        }
        try { parse("Bad,-1");throw new AssertionError(); } catch(IllegalArgumentException expected) {}
    }
}
