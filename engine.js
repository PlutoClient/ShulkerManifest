'use strict';
const Manifest=(()=>{
    function columns(line) {
        if(line.includes('|')) return line.replace(/^\||\|$/g,'').split('|').map(v=>v.trim());
        if(line.includes('\t')) return line.split('\t').map(v=>v.trim());
        const result=[];
        let text='', inside=false;
        for(let i=0;i<line.length;i++) {
            const c=line[i];
            if(c==='"') {
                if(inside && line[i+1]==='"') {text+='"';i++;}
                else inside=!inside;
            } else if(!inside && c===',') {result.push(text.trim());text='';}
            else text+=c;
        }
        if(inside) throw Error('Unterminated quote.');
        result.push(text.trim());
        return result;
    }
    function amount(text,max=10000000) {
        const s=String(text);
        if(!/^(?:\d+|\d{1,3}(?:,\d{3})+)$/.test(s)) throw Error('Expected a whole number, got '+s.slice(0,40));
        const n=Number(s.replaceAll(',',''));
        if(n>max) throw Error('Number exceeds '+max);
        return n;
    }
    function parse(text) {
        if(typeof text!=='string'||text.length>500000) throw Error('Use up to 500,000 characters.');
        const data=new Map();
        let headers;
        const lines=text.split(/\r?\n/);
        for(let i=0;i<lines.length;i++) {
            const line=lines[i].trim();
            if(!line || line.startsWith('#') || /^[+=:| -]+$/.test(line) || /^material list for\b/i.test(line)) continue;
            try {
                const cells=columns(line);
                const labels=cells.map(s=>s.toLowerCase());
                if(['item','material','name'].includes(labels[0]) && (labels.includes('total')||labels.includes('missing'))) {
                    headers=labels;
                    continue;
                }
                const fields=headers || (cells.length===4?['item','total','missing','available']:['item','total']);
                if(fields.length!==cells.length) throw Error('Wrong column count. Use Item,Total or add a header.');
                const get=key=>cells[fields.indexOf(key)];
                const name=cells[0];
                if(!name || name.length>120) throw Error('Check item name.');
                const total=amount(get('total')??get('missing'));
                const missing=amount(get('missing')??total);
                const available=amount(get('available')??0);
                const stack=amount(get('stack')??64,64);
                if(stack<1 || missing>total) throw Error('Check stack size and missing count.');
                if(data.has(name)) throw Error('Repeated material. Combine rows for '+name+' first.');
                data.set(name,{name,total,missing,available,stack});
                if(data.size>500) throw Error('Limit is 500 materials.');
            } catch(e) {throw Error('Line '+(i+1)+' · '+e.message);}
        }
        if(!data.size) throw Error('Add at least one item.');
        return [...data.values()];
    }

    function plan(rows,mode,perTrip) {
        if(!['gather','missing','total'].includes(mode)) throw Error('Unknown planning mode.');
        if(!Number.isInteger(perTrip) || perTrip<1 || perTrip>36) throw Error('Choose 1–36 boxes per trip.');
        const slots=[], boxes=[];
        let items=0;
        for(const row of rows) {
            const count=mode==='gather'?Math.max(0,row.missing-row.available):row[mode];
            items+=count;
            const n=Math.ceil(count/row.stack);
            if(n+slots.length>27000) throw Error('More than 1,000 boxes. Split the build into stages.');
            for(let i=0;i<n;i++) {
                const slot={name:row.name,qty:Math.min(row.stack,count-i*row.stack),max:row.stack};
                if(slots.length%27===0) boxes.push({id:boxes.length+1,trip:1+Math.floor(boxes.length/perTrip),slots:[]});
                boxes[boxes.length-1].slots.push(slot);
                slots.push(slot);
            }
        }
        return {boxes,items,stacks:slots.length,trips:Math.ceil(boxes.length/perTrip)};
    }
    function restore(text) {
        const obj=JSON.parse(text);
        if(obj?.version!==1 || !Array.isArray(obj.done)) throw Error('Expected a version 1 manifest.');
        const result=plan(parse(obj.text),obj.mode,obj.perTrip);
        if(!obj.done.every(i=>Number.isInteger(i)&&i>=1&&i<=result.boxes.length)) throw Error('Invalid packed box number.');
        return {...obj,result};
    }
    return {columns,parse,plan,restore};
})();
if(typeof module!=='undefined') module.exports=Manifest;
