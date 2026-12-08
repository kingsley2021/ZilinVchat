package org.jitsi.impl.neomedia.codec.audio.silk;

import java.util.Arrays;
import java.util.Random;

/** Does not require Android or the upstream jar. Exercises the replacement math with assertions on. */
public final class SilkCovarianceSelfTest {
    static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);}
    static void near(double a,double b,double tol,String label){check(Math.abs(a-b)<=tol,label+" got="+a+" expected="+b);}
    public static void main(String[] args){
        int d=5,offset=13,co=3,L=80;
        float[] x=new float[L+d+8],m=new float[offset+d*d+4],v=new float[d];
        Arrays.fill(x,2f);Arrays.fill(m,-1234f);
        CorrMatrixFLP.SKP_Silk_corrMatrix_FLP(x,2,L,d,m,offset);
        CorrMatrixFLP.SKP_Silk_corrVector_FLP(x,2,x,4,L,d,v);
        // Upstream left the first off-diagonal entries unwritten. All 25 must now be 320.
        for(int i=0;i<d*d;i++)near(m[offset+i],320,0,"constant Gram element "+i);
        for(int i=0;i<d;i++)near(v[i],320,0,"constant vector");
        check(m[offset-1]==-1234f&&m[offset+d*d]==-1234f,"matrix offset isolation");
        float[] c=new float[co+d];c[co]=1;
        float energy=ZilinResidualCovariance.compute(c,co,m,offset,v,320,d);
        check(Float.isFinite(energy)&&energy>0,"perfect prediction regularized");
        // Degenerate and explicitly inconsistent finite inputs are safe; non-finite inputs are not.
        near(ZilinResidualCovariance.compute(new float[]{0},0,new float[]{0},0,new float[]{0},0,1),1,0,"silence floor");
        near(ZilinResidualCovariance.compute(new float[]{1},0,new float[]{1},0,new float[]{100},4,1),4,0,"conservative finite fallback");
        try{ZilinResidualCovariance.compute(new float[]{Float.NaN},0,new float[]{1},0,new float[]{1},1,1);throw new AssertionError("NaN accepted");}catch(ArithmeticException expected){}
        Random random=new Random(116);
        for(int n=0;n<1000;n++){
            for(int i=0;i<x.length;i++)x[i]=random.nextInt(65536)-32768;
            Arrays.fill(m,-1234f);
            CorrMatrixFLP.SKP_Silk_corrMatrix_FLP(x,2,L,d,m,offset);
            CorrMatrixFLP.SKP_Silk_corrVector_FLP(x,2,x,4,L,d,v);
            for(int i=0;i<d;i++)c[co+i]=random.nextFloat()*2-1;
            double targetEnergy=0,reference=0;
            for(int k=0;k<L;k++){
                double t=x[4+k],e=t;targetEnergy+=t*t;
                for(int i=0;i<d;i++)e-=(double)c[co+i]*x[2+d-1-i+k];
                reference+=e*e;
            }
            float actual=ZilinResidualCovariance.compute(c,co,m,offset,v,(float)targetEnergy,d);
            near(actual,reference,Math.max(1,reference*1e-5),"random residual");
            for(int i=0;i<d;i++)for(int j=0;j<d;j++){
                double expected=0;for(int k=0;k<L;k++)expected+=(double)x[2+d-1-i+k]*x[2+d-1-j+k];
                near(m[offset+i*d+j],expected,Math.max(1,Math.abs(expected)*1e-6),"random Gram");
            }
            check(m[offset-1]==-1234f&&m[offset+d*d]==-1234f,"random offset isolation");
        }
        System.out.println("SilkCovarianceSelfTest PASS (1000 random Gram/residual cases, offsets, degeneracy, finite/NaN)");
    }
}
