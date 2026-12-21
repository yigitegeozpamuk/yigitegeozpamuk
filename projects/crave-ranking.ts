export type RankableVideo = {
 id: string;
 category_id?: string | null;
 editorial_score: number;
 discovered_at: string;
};
export type Interest = Record<string, number>;

/** Deterministic editorial + interest + freshness score. No fabricated popularity metrics. */
export function rankVideos<T extends RankableVideo>(videos: T[], interests: Interest, seed: string): T[] {
  return [...videos].sort((a,b) => score(b, interests, seed)-score(a, interests, seed));
}
export function score(v: RankableVideo, interests: Interest, seed: string): number {
  const interest = v.category_id ? Math.min(1, Math.max(0, interests[v.category_id] ?? 0)) : 0;
  const editorial = Math.max(0, Math.min(1, (v.editorial_score-1)/4));
  const ageDays = Math.max(0, (Date.now()-Date.parse(v.discovered_at))/86400000);
  const freshness = 1/(1+ageDays/30);
  let h=2166136261;
  for (const ch of seed+v.id) h=Math.imul(h ^ ch.charCodeAt(0), 16777619)>>>0;
  const exploration = h / 4294967295;
  return interest*0.4 + exploration*0.25 + editorial*0.2 + freshness*0.15;
}
/** Mix adjacent categories to avoid a monotonous streak. */
export function diversify<T extends RankableVideo>(videos: T[]): T[] {
  const remaining=[...videos], output:T[]=[];
  while(remaining.length){
    const last=output.at(-1)?.category_id;
    const nextIndex=last ? remaining.findIndex(v=>v.category_id !== last) : 0;
    output.push(remaining.splice(nextIndex>=0?nextIndex:0,1)[0]);
  }
  return output;
}
