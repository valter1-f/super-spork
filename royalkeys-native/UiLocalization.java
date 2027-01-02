package mz.valterfernandomanuessa.royalkeys;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.preference.PreferenceManager;
import android.view.View;
import java.util.Locale;

/** Independent UI locale shared by Settings and the scoped IME surfaces. */
public final class UiLocalization {
    public static final String PREF_UI_LANGUAGE="ui_language";
    private UiLocalization(){}
    public static String getLanguage(Context context){
        String value=PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_UI_LANGUAGE,"pt");
        switch(value){case "en":case "es":case "fr":case "ar":case "hi":case "bn":case "km":case "fa":case "id":case "uk":return value;default:return "pt";}
    }
    public static Context localizedContext(Context context){
        Locale locale=Locale.forLanguageTag(getLanguage(context));
        Configuration configuration=new Configuration(context.getResources().getConfiguration());
        if(Build.VERSION.SDK_INT>=24)configuration.setLocales(new android.os.LocaleList(locale));else configuration.locale=locale;
        return context.createConfigurationContext(configuration);
    }
    public static void applyDirection(View view,Context context){
        if(Build.VERSION.SDK_INT>=17)view.setLayoutDirection(context.getResources().getConfiguration().getLayoutDirection());
    }
}
