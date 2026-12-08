/*
 * Copyright @ 2015 Atlassian Pty Ltd
 * Modified for ZilinVchat, 2026. Licensed under the Apache License, Version 2.0.
 * http://www.apache.org/licenses/LICENSE-2.0
 * Distributed on an AS IS BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 * Based on libjitsi ResidualEnergyFLP, commit 6c95bf2236610e0d2c47109a73501b2078963f9f.
 */
package org.jitsi.impl.neomedia.codec.audio.silk;

/** Double-precision quadratic form with finite, bounded regularization. */
final class ZilinResidualCovariance {
    private ZilinResidualCovariance(){}
    static final int ITERATIONS=10;
    static final float FACTOR=1e-8f;
    static float compute(float[] c,int co,float[] matrix,int mo,float[] vector,float value,int d){
        if(d<1||co<0||mo<0||(long)co+d>c.length||(long)mo+(long)d*d>matrix.length||vector.length<d)
            throw new IllegalArgumentException("silk_residual_bounds");
        if(!Float.isFinite(value)||value<0)throw new ArithmeticException("silk_residual_invalid_energy");
        double scale=Math.max(1.0,Math.abs(value));
        for(int i=0;i<d;i++){
            if(!Float.isFinite(c[co+i])||!Float.isFinite(vector[i]))throw new ArithmeticException("silk_residual_nonfinite");
            for(int j=0;j<d;j++){
                float v=matrix[mo+i*d+j];
                if(!Float.isFinite(v))throw new ArithmeticException("silk_residual_nonfinite");
                scale=Math.max(scale,Math.abs((double)v));
            }
        }
        // Ensure a correction is representable in the float matrix, even for large diagonals.
        double ridge=Math.max(FACTOR*scale,(double)Math.ulp((float)scale));
        for(int attempt=0;attempt<ITERATIONS;attempt++){
            double energy=value;
            for(int i=0;i<d;i++){
                double ci=c[co+i];
                energy-=2.0*ci*vector[i];
                energy+=ci*ci*matrix[mo+i*d+i];
                for(int j=i+1;j<d;j++)energy+=2.0*ci*c[co+j]*matrix[mo+j*d+i];
            }
            if(!Double.isFinite(energy)||energy>Float.MAX_VALUE)throw new ArithmeticException("silk_residual_nonfinite");
            if(energy>0)return Math.max(Float.MIN_NORMAL,(float)energy);
            for(int i=0;i<d;i++){
                int k=mo+i*d+i;
                double next=matrix[k]+ridge;
                if(!Double.isFinite(next)||Math.abs(next)>Float.MAX_VALUE)throw new ArithmeticException("silk_residual_regularization_overflow");
                matrix[k]=(float)next;
            }
            ridge*=2.0;
        }
        // The upstream routine already specifies a positive fallback after all retries.
        // For finite inconsistent inputs use a conservative no-prediction energy, not an
        // artificially tiny value that would overstate the prediction gain. NaN/Inf fail above.
        return Math.max(1.0f,value);
    }
}
