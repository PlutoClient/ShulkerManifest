const test=require('node:test'),assert=require('node:assert/strict');
const {parse,plan,restore}=require('./engine.js');
test('Litematica-style border and formatted counts',()=>{
    const text=['+-----+','| Item | Total | Missing | Available |','| Oak | 2,000 | 1,530 | 40 |','+-----+'].join('\n');
    const rows=parse(text);
    assert.equal(plan(rows,'gather',2).items,1490);
    assert.equal(plan(rows,'total',2).items,2000);
    assert.equal(plan(rows,'missing',2).items,1530);
});
test('quoted names, TSV, no negative demand, custom stacks',()=>{
    const rows=parse('Item,Total,Available,Stack\n"Water, fresh",2,10,1\nSign,17,0,16');
    assert.equal(rows[0].name,'Water, fresh');
    assert.deepEqual(plan(rows,'gather',1).boxes[0].slots.map(s=>s.qty),[16,1]);
    assert.equal(parse('Oak\t4')[0].total,4);
});
test('trip and slot boundaries',()=>{
    const result=plan(parse('Stone,3457'),'total',2);
    assert.deepEqual(result.boxes.map(b=>b.slots.length),[27,27,1]);
    assert.equal(result.boxes[2].trip,2);
    assert.equal(result.boxes[2].slots[0].qty,1);
});
test('reject inconsistent or unbounded input',()=>{
    for(const s of ['A,-1','A,0.3','A,1\nA,5','Item,Total,Stack\nA,2,0','A,10,11,0']) assert.throws(()=>parse(s));
    assert.throws(()=>plan(parse('A,9000000'),'total',3));
});
test('saved plans regenerate rather than trusting slot data',()=>{
    const data={version:1,text:'A,64',mode:'total',perTrip:1,done:[1],result:{}};
    assert.equal(restore(JSON.stringify(data)).result.stacks,1);
    data.done=[2];
    assert.throws(()=>restore(JSON.stringify(data)));
});
test('material conservation across variable capacities',()=>{
    for(let max=1;max<=64;max++) {
        const r=plan(parse('Item,Total,Stack\nBlock,2049,'+max),'total',3);
        assert.ok(r.boxes.every(b=>b.slots.length<=27));
        assert.equal(r.boxes.flatMap(b=>b.slots).reduce((n,s)=>n+s.qty,0),2049);
    }
});
