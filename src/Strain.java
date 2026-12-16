package chronicles.expansion;

/** One update per second, thresholds independent of tick rate. */
record Strain(int fatigue,int fear){
    Strain next(boolean running,boolean resting,boolean sleeping,boolean dark,boolean calm,int endurance,int courage){
        if(sleeping)return new Strain(0,0);
        int tired=running?fatigue+1:resting?fatigue-3:fatigue-1;
        int alarm=dark&&!calm?fear+1:fear-4;
        return new Strain(Math.min(endurance,Math.max(0,tired)),Math.min(courage,Math.max(0,alarm)));
    }
    float cost(int endurance,int courage){
        return (fatigue>=endurance?0.04f:0)+(fear>=courage?0.025f:0);
    }
}
