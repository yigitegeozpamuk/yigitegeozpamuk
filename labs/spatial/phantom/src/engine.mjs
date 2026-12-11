export const scenarios = {
 nominal:{name:'Normal operation',description:'Stable power, thermal conditions and communication.'},
 network:{name:'Communication outage',description:'A simulated communication failure tests the hold policy.'},
 thermal:{name:'Thermal overload',description:'A cooling fault raises the simulated motor temperature.'},
 battery:{name:'Low battery',description:'An accelerated battery drain tests protective shutdown.'},
 compound:{name:'Combined failure',description:'Communication, cooling and battery degradation occur together.'}
};
export const policies={guarded:'Guarded controller',baseline:'Unprotected baseline'};
export const DT=.2, LIMIT=60;
export function createRun(scenario='network',policy='guarded',seed=42){
 if(!Object.hasOwn(scenarios,scenario)||!Object.hasOwn(policies,policy))throw Error('Unknown configuration');
 return {scenario,policy,seed:seed>>>0,tick:0,time:0,units:Array.from({length:3},(_,i)=>({id:i+1,battery:95-i*4,temp:38+i*2,link:100,state:'Running',progress:0,unsafe:0,hold:0})),events:[],history:[]};
}
function rnd(s){s.seed=(Math.imul(1664525,s.seed)+1013904223)>>>0;return s.seed/4294967296}
export function step(s){
 if(s.time>=LIMIT)return s;
 s.tick++;s.time=Math.min(LIMIT,+(s.tick*DT).toFixed(2));
 const active=s.time>=12&&s.time<32;
 for(const u of s.units){
  const affected=u.id===2, multi=s.scenario==='compound';
  const network=affected&&active&&(s.scenario==='network'||multi);
  const thermal=affected&&s.time>=12&&(s.scenario==='thermal'||multi);
  const drain=affected&&s.time>=12&&(s.scenario==='battery'||multi);
  u.link=network?0:Math.round(98+rnd(s)*2);
  u.battery=Math.max(0,u.battery-DT*(drain?2.3:u.state==='Running'?.12:.025));
  const target=thermal?(u.state==='Running'?105:67):u.state==='Running'?52:35;
  u.temp+=(target-u.temp)*DT*.12;
  const bad=u.link<30||u.temp>=70||u.battery<=20;
  const cause=u.link<30?'Communication lost':u.temp>=70?'Thermal limit':u.battery<=20?'Battery reserve':'Conditions recovered';
  const next=s.policy==='guarded'&&bad?'Hold':'Running';
  if(next!==u.state)s.events.push({time:s.time,unit:u.id,event:next==='Hold'?cause:'Conditions recovered',state:next});
  if(bad&&next==='Running')u.unsafe+=DT;
  if(next==='Hold')u.hold+=DT;
  else u.progress+=DT;
  u.state=next;
 }
 s.history.push({time:s.time,temp:s.units[1].temp,link:s.units[1].link,battery:s.units[1].battery,hold:s.units[1].state==='Hold'});
 return s;
}
export function runScenario(scenario,policy,seed=42){const s=createRun(scenario,policy,seed);while(s.time<LIMIT)step(s);return s;}
export function metrics(s){const sum=k=>s.units.reduce((a,u)=>a+u[k],0);return {unsafe:+sum('unsafe').toFixed(1),hold:+sum('hold').toFixed(1),availability:s.time?+(100*sum('progress')/(s.time*s.units.length)).toFixed(1):100,events:s.events.length};}
export function benchmark(){return Object.keys(scenarios).map(id=>({id,name:scenarios[id].name,baseline:metrics(runScenario(id,'baseline')),guarded:metrics(runScenario(id,'guarded'))}));}
