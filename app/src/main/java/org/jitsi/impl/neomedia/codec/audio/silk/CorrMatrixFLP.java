/*
 * Copyright @ 2015 Atlassian Pty Ltd
 * Modified for ZilinVchat, 2026. Licensed under the Apache License, Version 2.0.
 * http://www.apache.org/licenses/LICENSE-2.0
 * Distributed on an AS IS BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 * Upstream: jitsi/libjitsi, commit 6c95bf2236610e0d2c47109a73501b2078963f9f.
 */
package org.jitsi.impl.neomedia.codec.audio.silk;

/** Complete Gram matrix, including the first row/column omitted by the pinned Java port. */
public class CorrMatrixFLP {
    static void SKP_Silk_corrVector_FLP(float[] x,int xOffset,float[] t,int tOffset,int length,int order,float[] xt){
        if(length<0||order<1||xOffset<0||tOffset<0||(long)xOffset+length+order-1>x.length||(long)tOffset+length>t.length||xt.length<order)
            throw new IllegalArgumentException("silk_correlation_bounds");
        for(int col=0;col<order;col++){
            int start=xOffset+order-1-col;
            double sum=0;
            for(int k=0;k<length;k++)sum+=(double)x[start+k]*t[tOffset+k];
            xt[col]=checked(sum);
        }
    }
    static void SKP_Silk_corrMatrix_FLP(float[] x,int xOffset,int length,int order,float[] xx,int offset){
        if(length<0||order<1||xOffset<0||offset<0||(long)xOffset+length+order-1>x.length||(long)offset+(long)order*order>xx.length)
            throw new IllegalArgumentException("silk_correlation_bounds");
        for(int i=0;i<order;i++)for(int j=i;j<order;j++){
            int a=xOffset+order-1-i,b=xOffset+order-1-j;
            double sum=0;
            for(int k=0;k<length;k++)sum+=(double)x[a+k]*x[b+k];
            float value=checked(sum);
            xx[offset+i*order+j]=value;
            xx[offset+j*order+i]=value;
        }
    }
    private static float checked(double v){
        if(!Double.isFinite(v)||Math.abs(v)>Float.MAX_VALUE)throw new ArithmeticException("silk_correlation_nonfinite");
        return (float)v;
    }
}
