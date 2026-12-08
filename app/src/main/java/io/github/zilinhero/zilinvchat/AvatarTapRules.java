package io.github.zilinhero.zilinvchat;

/** Pure gesture bookkeeping; no account or message data. */
final class AvatarTapRules {
    private AvatarTapRules() {}
    static boolean within(float x,float y,float prevX,float prevY,int slop){
        double dx=x-prevX,dy=y-prevY;
        return dx*dx+dy*dy <= (double)slop*slop;
    }
    static boolean doubleTap(long down,long lastUp,long timeout,float x,float y,float prevX,float prevY,int slop){
        return lastUp>=0 && down>=lastUp && down-lastUp<=timeout && within(x,y,prevX,prevY,slop);
    }
    static boolean shortTap(long down,long up,long maxDuration,boolean moved){
        return !moved && down>=0 && up>=down && up-down<maxDuration;
    }
}
