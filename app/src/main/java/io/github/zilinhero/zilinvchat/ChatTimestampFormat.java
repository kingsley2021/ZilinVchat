package io.github.zilinhero.zilinvchat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
/** Compact, local time, preserving the date on historical messages. */
final class ChatTimestampFormat {
    private ChatTimestampFormat(){}
    static String[] avatarLines(String formatted){return formatted.split(" ",2);}
    static String format(long time,long now){
        Calendar a=Calendar.getInstance(),b=Calendar.getInstance();a.setTimeInMillis(time);b.setTimeInMillis(now);
        boolean year=a.get(Calendar.YEAR)==b.get(Calendar.YEAR);
        String pattern=year && a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR)?"HH:mm:ss":year?"MM-dd HH:mm:ss":"yyyy-MM-dd HH:mm:ss";
        return new SimpleDateFormat(pattern,Locale.ROOT).format(new Date(time));
    }
}
