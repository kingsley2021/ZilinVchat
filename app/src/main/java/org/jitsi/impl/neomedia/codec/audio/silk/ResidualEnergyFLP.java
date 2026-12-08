/*
 * Copyright @ 2015 Atlassian Pty Ltd
 * Modified for ZilinVchat, 2026. Licensed under the Apache License, Version 2.0.
 * http://www.apache.org/licenses/LICENSE-2.0
 * Distributed on an AS IS BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND.
 * Upstream: jitsi/libjitsi, commit 6c95bf2236610e0d2c47109a73501b2078963f9f.
 */
package org.jitsi.impl.neomedia.codec.audio.silk;

import static org.jitsi.impl.neomedia.codec.audio.silk.Define.*;

public class ResidualEnergyFLP {
    static final int MAX_ITERATIONS_RESIDUAL_NRG=ZilinResidualCovariance.ITERATIONS;
    static final float REGULARIZATION_FACTOR=ZilinResidualCovariance.FACTOR;
    static float SKP_Silk_residual_energy_covar_FLP(float[] c,int co,float[] matrix,int mo,float[] vector,float value,int d){
        return ZilinResidualCovariance.compute(c,co,matrix,mo,vector,value,d);
    }
    /** Preserve the upstream LPC subframe filtering/energy calculation. */
    static void SKP_Silk_residual_energy_FLP(float[] nrgs,float[] x,float[][] a,float[] gains,int subfr_length,int LPC_order){
        float[] residual=new float[(MAX_FRAME_LENGTH+NB_SUBFR*MAX_LPC_ORDER)/2];
        int shift=LPC_order+subfr_length;
        for(int half=0;half<2;half++){
            LPCAnalysisFilterFLP.SKP_Silk_LPC_analysis_filter_FLP(residual,a[half],x,2*half*shift,2*shift,LPC_order);
            for(int j=0;j<2;j++){
                int k=2*half+j;
                nrgs[k]=(float)(gains[k]*gains[k]*EnergyFLP.SKP_Silk_energy_FLP(residual,LPC_order+j*shift,subfr_length));
            }
        }
    }
}
