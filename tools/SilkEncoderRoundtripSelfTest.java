package io.github.zilinhero.zilinvchat;
import org.jitsi.impl.neomedia.codec.audio.silk.ZilinSilkEncoder;
import org.jitsi.impl.neomedia.codec.audio.silk.ZilinSilkDecoder;
/** Requires the actual pinned libjitsi core JAR and the two adapters. No Android needed. */
public final class SilkEncoderRoundtripSelfTest {
    public static void main(String[] args)throws Exception{
        int success=0;
        for(int[] profile:new int[][]{{16000,0,32000},{16000,2,40000},{24000,0,40000}}){
            int rate=profile[0],frameSize=rate/50;
            try{
                ZilinSilkEncoder enc=new ZilinSilkEncoder(rate,profile[1],profile[2]);
                ZilinSilkDecoder dec=new ZilinSilkDecoder(24000);
                short[] input=new short[frameSize],pcm=new short[960];byte[] packet=new byte[250];
                long samples=0;double power=0;
                for(int i=0;i<933;i++){
                    for(int j=0;j<frameSize;j++){
                        double t=(i*frameSize+j)/(double)rate;
                        input[j]=(short)(5000*(0.5+0.5*Math.sin(t*8))*Math.sin(t*2*Math.PI*180)+1500*Math.sin(t*2*Math.PI*720));
                    }
                    int n=enc.encode(input,packet),frames=0;
                    do{if(++frames>5)throw new AssertionError("packet frame count");int count=dec.decode(packet,n,pcm);samples+=count;for(int k=0;k<count;k++)power+=(double)pcm[k]*pcm[k];}while(dec.more());
                }
                if(Math.abs(samples-933L*480)>960||Math.sqrt(power/samples)<100)throw new AssertionError("roundtrip duration or signal");
                success++;System.out.println("PASS rate="+rate+" complexity="+profile[1]+" samples="+samples);
            }catch(Exception|AssertionError e){System.out.println("FAIL rate="+rate+" complexity="+profile[1]);e.printStackTrace(System.out);}
        }
        if(success==0)throw new AssertionError("all encoder profiles failed");
    }
}
