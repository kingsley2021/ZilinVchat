package org.jitsi.impl.neomedia.codec.audio.silk;

import java.io.IOException;

/** Minimal adapter to the pinned Java SILK SDK. One packet per 20 ms. */
public final class ZilinSilkEncoder {
    public static final String NUMERIC_REVISION="gram_covariance_v1";
    private static final int MAX_PACKET_BYTES=250; // same cap as upstream JavaEncoder
    private final SKP_Silk_encoder_state_FLP state=new SKP_Silk_encoder_state_FLP();
    private final SKP_SILK_SDK_EncControlStruct control=new SKP_SILK_SDK_EncControlStruct();
    private final short[] length=new short[1];
    public ZilinSilkEncoder(int rate,int complexity,int bitrate)throws IOException{
        if(rate!=8000&&rate!=16000&&rate!=24000)throw new IOException("silk_rate");
        if(complexity!=0&&complexity!=2)throw new IOException("silk_complexity");
        if(bitrate<16000||bitrate>40000)throw new IOException("silk_bitrate");
        if(EncAPI.SKP_Silk_SDK_InitEncoder(state,control)!=0)throw new IOException("silk_encoder_init");
        control.API_sampleRate=rate;control.maxInternalSampleRate=rate;control.packetSize=rate/50;
        control.bitRate=bitrate;control.complexity=complexity;control.packetLossPercentage=0;
        control.useInBandFEC=0;control.useDTX=0;
    }
    public int encode(short[] samples,byte[] output)throws IOException{
        if(samples.length!=control.packetSize||output.length<MAX_PACKET_BYTES)throw new IOException("silk_encoder_input");
        length[0]=MAX_PACKET_BYTES;
        int rc=EncAPI.SKP_Silk_SDK_Encode(state,control,samples,0,samples.length,output,0,length);
        if(rc!=0||length[0]<=0||length[0]>MAX_PACKET_BYTES)throw new IOException("silk_encode_status_"+rc);
        return length[0];
    }
}
