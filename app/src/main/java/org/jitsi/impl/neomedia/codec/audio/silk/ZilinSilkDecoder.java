package org.jitsi.impl.neomedia.codec.audio.silk;

import java.io.IOException;

/** Adapter to libjitsi's package-private Java SILK SDK; no playback or native library. */
public final class ZilinSilkDecoder {
    private final SKP_Silk_decoder_state state = new SKP_Silk_decoder_state();
    private final SKP_SILK_SDK_DecControlStruct control = new SKP_SILK_SDK_DecControlStruct();
    private final short[] count = new short[1];
    public ZilinSilkDecoder(int rate) throws IOException {
        control.API_sampleRate=rate;
        if(DecAPI.SKP_Silk_SDK_InitDecoder(state)!=0)throw new IOException("silk_init");
    }
    public int decode(byte[] packet, int size, short[] pcm) throws IOException {
        count[0]=(short)pcm.length;
        int result=DecAPI.SKP_Silk_SDK_Decode(state,control,size==0?1:0,packet,0,size,pcm,0,count);
        if(result!=0||count[0]<=0||count[0]>pcm.length)throw new IOException("silk_decode_status_"+result);
        return count[0];
    }
    public boolean more(){return control.moreInternalDecoderFrames!=0;}
}
