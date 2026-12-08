package io.github.zilinhero.zilinvchat;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.AudioFormat;
import android.os.SystemClock;
import java.io.*;
import java.nio.ByteBuffer;
import org.jitsi.impl.neomedia.codec.audio.silk.ZilinSilkDecoder;

/** Offline decoding of the selected, already verified voice file. */
final class VoiceWavDecoder {
    private VoiceWavDecoder(){}
    static int decode(File source,String codec,File pcm)throws IOException{
        if("silk".equals(codec)){silk(source,pcm);return VoiceWavRules.SILK_RATE;}
        if("amr".equals(codec)||"awb".equals(codec))return platform(source,pcm,codec);
        if("opus_ogg".equals(codec))return platform(source,pcm,codec);
        throw new IOException("unsupported_codec");
    }
    private static void silk(File source,File pcm)throws IOException{
        ZilinSilkDecoder decoder=new ZilinSilkDecoder(VoiceWavRules.SILK_RATE);
        long bytes=0;int packets=0;long deadline=SystemClock.elapsedRealtime()+30000;
        byte[] packet=new byte[1024], raw=new byte[960*2];short[] samples=new short[960];
        try(InputStream in=new BufferedInputStream(new FileInputStream(source));OutputStream out=new BufferedOutputStream(new FileOutputStream(pcm))){
            VoiceWavRules.readSilkHeader(in);int n;
            while((n=VoiceWavRules.readPacket(in,packet))>=0){
                if(++packets>15000||SystemClock.elapsedRealtime()>deadline)throw new IOException("silk_limit");
                int frames=0;do{
                    if(++frames>5)throw new IOException("silk_frame_limit");
                    int count=decoder.decode(packet,n,samples);
                    bytes+=count*2L;if(bytes>VoiceWavRules.MAX_PCM)throw new IOException("pcm_limit");
                    for(int i=0;i<count;i++){raw[2*i]=(byte)samples[i];raw[2*i+1]=(byte)(samples[i]>>8);}out.write(raw,0,count*2);
                }while(decoder.more());
            }
        }
        if(bytes<=0||pcm.length()!=bytes)throw new IOException("empty_pcm");
    }
    private static int platform(File source,File pcm,String codec)throws IOException{
        MediaExtractor extractor=new MediaExtractor();MediaCodec decoder=null;
        boolean opus="opus_ogg".equals(codec);
        int rate=opus?48000:"awb".equals(codec)?16000:8000;long bytes=0;
        try(OutputStream out=new BufferedOutputStream(new FileOutputStream(pcm))){
            extractor.setDataSource(source.getAbsolutePath());int track=-1;MediaFormat format=null;
            String expected=opus?"audio/opus":"awb".equals(codec)?"audio/amr-wb":"audio/3gpp";
            for(int i=0;i<extractor.getTrackCount();i++){
                MediaFormat f=extractor.getTrackFormat(i);if(expected.equals(f.getString(MediaFormat.KEY_MIME))){track=i;format=f;break;}
            }
            if(track<0||format==null)throw new IOException("audio_track");
            if(opus){rate=format.getInteger(MediaFormat.KEY_SAMPLE_RATE);if(!VoiceWavRules.validRate(rate)||format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)!=1)throw new IOException("opus_track_format");}
            extractor.selectTrack(track);decoder=MediaCodec.createDecoderByType(expected);decoder.configure(format,null,null,0);decoder.start();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean inputDone=false,outputDone=false;
            long deadline=SystemClock.elapsedRealtime()+30000;byte[] scratch=new byte[32768];
            while(!outputDone){
                if(SystemClock.elapsedRealtime()>deadline)throw new IOException("audio_timeout");
                if(!inputDone){int i=decoder.dequeueInputBuffer(10000);if(i>=0){ByteBuffer b=decoder.getInputBuffer(i);if(b==null)throw new IOException("amr_input");b.clear();int n=extractor.readSampleData(b,0);if(n<0){decoder.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputDone=true;}else{decoder.queueInputBuffer(i,0,n,Math.max(0,extractor.getSampleTime()),0);extractor.advance();}}}
                int i=decoder.dequeueOutputBuffer(info,10000);
                if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){MediaFormat f=decoder.getOutputFormat();int actualRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);if(opus&&bytes==0&&VoiceWavRules.validRate(actualRate))rate=actualRate;if(f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)!=1||actualRate!=rate||(f.containsKey(MediaFormat.KEY_PCM_ENCODING)&&f.getInteger(MediaFormat.KEY_PCM_ENCODING)!=AudioFormat.ENCODING_PCM_16BIT))throw new IOException("audio_output_format");}
                else if(i>=0){try{ByteBuffer b=decoder.getOutputBuffer(i);if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){if(b==null||info.offset<0||info.size<0||(long)info.offset+info.size>b.capacity())throw new IOException("amr_output");bytes+=info.size;if(bytes>VoiceWavRules.MAX_PCM)throw new IOException("pcm_limit");b.position(info.offset);b.limit(info.offset+info.size);while(b.hasRemaining()){int n=Math.min(b.remaining(),scratch.length);b.get(scratch,0,n);out.write(scratch,0,n);}}outputDone=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;}finally{decoder.releaseOutputBuffer(i,false);}}
            }
        }finally{if(decoder!=null){try{decoder.stop();}catch(Exception ignored){}try{decoder.release();}catch(Exception ignored){}}extractor.release();}
        if(bytes<=0||(bytes&1)!=0||pcm.length()!=bytes)throw new IOException("empty_pcm");return rate;
    }
}
