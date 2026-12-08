package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.jitsi.impl.neomedia.codec.audio.silk.ZilinSilkEncoder;

/** Shared source validation and normalization, used by exact PLAY_8080, CN_8080 and OEM_8080. */
final class VoiceLocalSource {
    private static final String TAG="ZilinVchat";
    final File file;final String codec;final boolean playback;
    private VoiceLocalSource(File f,String c,boolean p){file=f;codec=c;playback=p;}
    static VoiceLocalSource resolve(Context ctx,String key,File played,int duration){
        if(!VoiceSaveRules.validKey(key))return null;
        VoiceLocalSource source=check(played,key,duration,true);
        if(source!=null)return source;
        if(played!=null&&VoiceSaveRules.matchesName(played.getName(),key)){
            Log.i(TAG,"VOICE_SOURCE_FALLBACK reason=playback_unrecognized "+VoiceLocalFormat.summary(played,duration));
            // The playback file can be a different representation. Check only exact-key siblings.
            File dir=played.getParentFile();if(dir!=null){
                for(String name:new String[]{key,"msg_"+key})for(String ext:new String[]{".amr",".silk",".awb",".opus",""}){
                    File f=new File(dir,name+ext);if(f.equals(played))continue;
                    source=check(f,key,duration,false);if(source!=null)return source;
                }
            }
        }
        File found=VoiceRelayReceivedResolver.resolveForSave(ctx,key,duration);
        return check(found,key,duration,false);
    }
    private static VoiceLocalSource check(File f,String key,int ms,boolean playback){
        if(f==null||!VoiceSaveRules.matchesName(f.getName(),key))return null;
        try{String c=VoiceLocalFormat.detect(f,ms);if(c!=null){Log.i(TAG,"VOICE_SOURCE_ACCEPT codec="+c+" origin="+(playback?"playback":"storage"));return new VoiceLocalSource(f,c,playback);}}catch(IOException ignored){}
        return null;
    }
    // Only called with a private snapshot of the exact favorite playback source.
    static VoiceLocalSource favoriteSnapshot(File f)throws IOException{
        String codec=VoiceLocalFormat.detect(f,-1);
        if(codec==null)throw new IOException("favorite_unknown_codec");
        return new VoiceLocalSource(f,codec,true);
    }
    int decode(Context ctx,File pcm)throws IOException{
        File input=file;File temp=null;long bytes=file.length(),modified=file.lastModified();
        try{
            if("opus_raw".equals(codec)){
                temp=File.createTempFile("zilin_opus_", ".ogg",ctx.getCacheDir());
                WechatOpusRaw.Info info=WechatOpusRaw.wrap(file,temp);
                Log.i(TAG,"VOICE_OPUS_WRAP_OK sourceRate="+info.sourceRate+" packets="+info.packets+" durationMs="+info.durationMs());
                int rate=VoiceWavDecoder.decode(temp,"opus_ogg",pcm);
                long decodedMs=pcm.length()*1000L/(rate*2L);
                if(Math.abs(decodedMs-info.durationMs())>120)throw new IOException("opus_duration_mismatch");
                if(file.length()!=bytes||file.lastModified()!=modified)throw new IOException("source_changed");
                Log.i(TAG,"VOICE_OPUS_DECODE_OK rate="+rate+" durationMs="+decodedMs);return rate;
            }
            if(VoiceLocalFormat.raw(codec)){
                temp=File.createTempFile("zilin_amr_", ".amr",ctx.getCacheDir());
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(temp))){VoiceLocalFormat.amrHeader(out,codec);copy(file,out);}
                input=temp;
            }
            int rate=VoiceWavDecoder.decode(input,VoiceLocalFormat.base(codec),pcm);
            if(file.length()!=bytes||file.lastModified()!=modified)throw new IOException("source_changed");
            return rate;
        }finally{if(temp!=null)temp.delete();}
    }
    /** Always prepare a separate file for non-native containers; never alter source. */
    File forForward(Context ctx)throws IOException{
        if("silk".equals(codec)&&VoiceForwardRelay.isPrefixedSilk(file))return file;
        File output=File.createTempFile("zilin_forward_", ".amr",ctx.getCacheDir());File pcm=null;boolean ok=false;
        try{
            long bytes=file.length(),modified=file.lastModified();
            if("silk".equals(codec)){
                try(InputStream in=new BufferedInputStream(new FileInputStream(file));OutputStream out=new BufferedOutputStream(new FileOutputStream(output))){
                    VoiceWavRules.readSilkHeader(in);writeHeader(out);byte[] packet=new byte[1024];int n,frames=0;
                    while((n=VoiceWavRules.readPacket(in,packet))>=0){if(++frames>15000)throw new IOException("silk_limit");writePacket(out,packet,n);}
                    if(frames==0)throw new IOException("empty_silk");
                }
                // Decode normalized SILK to ensure the envelope is not simply a mislabeled file.
                pcm=File.createTempFile("zilin_forward_check_",".pcm",ctx.getCacheDir());VoiceWavDecoder.decode(output,"silk",pcm);
            }else{
                pcm=File.createTempFile("zilin_forward_",".pcm",ctx.getCacheDir());int rate=decode(ctx,pcm);
                normalizePcm(ctx,pcm,rate,output);
            }
            if(file.length()!=bytes||file.lastModified()!=modified||!VoiceForwardRelay.isPrefixedSilk(output))throw new IOException("forward_source_invalid");
            ok=true;Log.i(TAG,"VOICE_SOURCE_NORMALIZED from="+codec+" to=silk_prefixed");return output;
        }finally{if(pcm!=null)pcm.delete();if(!ok)output.delete();}
    }
    /** Retry with fresh codec state, never reuse partially encoded output or overwrite source PCM. */
    private static void normalizePcm(Context ctx,File pcm,int rate,File output)throws IOException{
        long originalMs=pcm.length()*1000L/(rate*2L);
        double inputRms=VoicePcmRate.rms(pcm);
        int first=rate==48000?16000:rate==12000?24000:rate;
        int[][] profiles=rate==48000?new int[][]{{16000,0,32000},{16000,2,40000},{24000,0,40000}}:
                new int[][]{{first,0,first==8000?16000:32000},{first,2,40000}};
        IOException last=null;
        for(int[] p:profiles){
            int target=p[0],complexity=p[1],bitrate=p[2];
            File converted=null,checked=null;String stage="resample";
            String profile="rate="+target+" complexity="+complexity+" bitrate="+bitrate;
            try{
                File input=pcm;
                if(rate!=target){
                    converted=File.createTempFile("zilin_forward_rate_", ".pcm",ctx.getCacheDir());
                    if(target==16000)VoicePcmRate.to16k(pcm,rate,converted);else VoicePcmRate.to24k(pcm,rate,converted);
                    input=converted;
                }
                Log.i(TAG,"VOICE_SILK_ENCODE_START "+profile+" numeric="+ZilinSilkEncoder.NUMERIC_REVISION);
                stage="encode";
                int packets=encode(input,target,complexity,bitrate,output);
                Log.i(TAG,"VOICE_SILK_ENCODE_OK "+profile+" packets="+packets);
                stage="verify_decode";
                checked=File.createTempFile("zilin_forward_check_", ".pcm",ctx.getCacheDir());
                int checkedRate=VoiceWavDecoder.decode(output,"silk",checked);
                long decodedMs=checked.length()*1000L/(checkedRate*2L);
                if(Math.abs(originalMs-decodedMs)>40)throw new IOException("forward_duration_mismatch");
                stage="verify_signal";
                if(inputRms>64&&VoicePcmRate.rms(checked)<inputRms/30)throw new IOException("forward_silent_output");
                if(!VoiceForwardRelay.isPrefixedSilk(output))throw new IOException("forward_source_invalid");
                Log.i(TAG,"VOICE_SILK_VERIFY_OK "+profile+" durationMs="+decodedMs);
                return;
            }catch(IOException|RuntimeException|AssertionError failure){
                String reason=failure instanceof IOException&&failure.getMessage()!=null&&failure.getMessage().matches("[A-Za-z0-9_-]{1,80}")?failure.getMessage():"codec_error";
                Log.w(TAG,"VOICE_SILK_PROFILE_FAILED "+profile+" stage="+stage+" kind="+failure.getClass().getSimpleName()+" reason="+reason+" at="+codecFrame(failure));
                last=new IOException("silk_profile_failed",failure);
                if(output.exists()&&!output.delete())throw new IOException("forward_temp_cleanup");
            }finally{if(converted!=null)converted.delete();if(checked!=null)checked.delete();}
        }
        throw last==null?new IOException("silk_no_profile"):last;
    }
    private static String codecFrame(Throwable t){
        for(StackTraceElement f:t.getStackTrace())if(f.getClassName().startsWith("org.jitsi.impl.neomedia.codec.audio.silk.")&&!f.getClassName().endsWith(".Typedef"))return f.getClassName()+"#"+f.getMethodName()+":"+f.getLineNumber();
        return "not_in_silk_core";
    }
    private static int encode(File pcm,int rate,int complexity,int bitrate,File output)throws IOException{
        if(pcm.length()<=0||pcm.length()>VoiceWavRules.MAX_PCM||(pcm.length()&1)!=0)throw new IOException("invalid_pcm");
        ZilinSilkEncoder encoder=new ZilinSilkEncoder(rate,complexity,bitrate);int samples=rate/50;short[] frame=new short[samples];byte[] packet=new byte[250];
        int count=0;long deadline=android.os.SystemClock.elapsedRealtime()+30000;
        try(InputStream in=new BufferedInputStream(new FileInputStream(pcm));OutputStream out=new BufferedOutputStream(new FileOutputStream(output))){
            writeHeader(out);while(true){int i=0;for(;i<samples;i++){int a=in.read();if(a<0)break;int b=in.read();if(b<0)throw new IOException("pcm_truncated");frame[i]=(short)(a|(b<<8));}if(i==0)break;
                java.util.Arrays.fill(frame,i,samples,(short)0);if(++count>3300||android.os.SystemClock.elapsedRealtime()>deadline)throw new IOException("encode_limit");int n;try{n=encoder.encode(frame,packet);}catch(IOException|RuntimeException|AssertionError e){Log.w(TAG,"VOICE_SILK_FRAME_FAILED frame="+count+" rate="+rate+" complexity="+complexity);throw e;}writePacket(out,packet,n);}
        }
        if(count==0)throw new IOException("empty_silk");return count;
    }
    private static void writeHeader(OutputStream out)throws IOException{out.write(2);out.write("#!SILK_V3".getBytes(StandardCharsets.US_ASCII));}
    private static void writePacket(OutputStream out,byte[] p,int n)throws IOException{if(n<0||n>p.length)throw new IOException("packet_size");out.write(n&255);out.write(n>>>8);out.write(p,0,n);}
    private static void copy(File source,OutputStream out)throws IOException{try(InputStream in=new FileInputStream(source)){byte[] b=new byte[32768];int n;long total=0;while((n=in.read(b))!=-1){if((total+=n)>VoiceSaveRules.MAX_BYTES)throw new IOException("source_limit");out.write(b,0,n);}}}
}
