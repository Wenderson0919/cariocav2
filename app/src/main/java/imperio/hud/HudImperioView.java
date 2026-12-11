package imperio.hud;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.nexion.online.R;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Camada visual recuperada do Império, ainda sem integração com o cliente.
 * Não presume que clicks, visibilidade, dados ou radar foram portados: a
 * integração precisa fornecer callbacks reais e escolher quando anexar/remover.
 */
public final class HudImperioView {
    public interface Acoes {
        void abrirMenu();
        void trocarArma();
        void radarPosicionado(int centroX, int centroY, int raio, int larguraCamada, int alturaCamada);
        boolean radarVisivel(boolean visivel);
        String formatarMunicao(int arma, int total);
        boolean iconesAtualizados(java.util.List<EstadoHudImperio.Icone> icones);
    }
    private final Activity activity;
    private final View root;
    private final Acoes acoes;
    private int armaAnterior = -1;
    public HudImperioView(Activity activity, ViewGroup parent, Acoes acoes) {
        if (activity == null || parent == null || acoes == null) throw new IllegalArgumentException();
        this.activity = activity; this.acoes = acoes;
        root = LayoutInflater.from(activity).inflate(R.layout.icorig_hud, parent, false);
        parent.addView(root);
        vis(R.id.icorig_target_notify,false);
        vis(R.id.icorig_hud_gpsactive,false);
        vis(R.id.icorig_hud_greenzone,false);
        vis(R.id.icorig_hud_logo_multi_text,false);
        vis(R.id.icorig_butt_torpedo,false);
        vis(R.id.icorig_hud_weapon,false);
        vis(R.id.icorig_hud_ammo,false);
        for (int i=1;i<=6;i++) vis(id("icorig_hud_star_"+i,"id"),false);
        text(R.id.icorig_hud_logo_text,"CARIOCA BRASIL");
        root.findViewById(R.id.icorig_menubutton).setOnClickListener(v -> acoes.abrirMenu());
        root.findViewById(R.id.icorig_hud_weapon).setOnClickListener(v -> acoes.trocarArma());
        root.findViewById(R.id.icorig_hud_down_layout).setOnClickListener(v -> acoes.trocarArma());
        View radar=root.findViewById(R.id.icorig_hud_bg);
        radar.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> notificarRadar(parent,v));
        radar.post(() -> notificarRadar(parent,radar));
    }
    private void notificarRadar(ViewGroup parent, View radar) {
        if (radar.getWidth()<=1 || radar.getHeight()<=1) return;
        int[] pos=new int[2], p=new int[2];
        radar.getLocationOnScreen(pos); parent.getLocationOnScreen(p);
        if (parent.getWidth()<=1 || parent.getHeight()<=1) return;
        acoes.radarPosicionado(pos[0]-p[0]+radar.getWidth()/2,
                pos[1]-p[1]+radar.getHeight()/2,Math.min(radar.getWidth(),radar.getHeight())/2,
                parent.getWidth(),parent.getHeight());
    }
    public void atualizar(EstadoHudImperio.Estado e) {
        // Chamador deve executar na thread da interface Android.
        barra(R.id.icorig_healthprogress,R.id.icorig_healthtext,e.hp);
        barra(R.id.icorig_armorprogress,R.id.icorig_armortext,e.colete);
        barra(R.id.icorig_satietyprogress,R.id.icorig_satietytext,e.fome);
        DecimalFormatSymbols sy=new DecimalFormatSymbols(Locale.US);sy.setGroupingSeparator('.');
        text(R.id.icorig_hud_money_textview,e.dinheiro==null?"—":new DecimalFormat("#,##0",sy).format(e.dinheiro));
        text(R.id.icorig_levelinfo,e.nivel==null?"NIVEL — [EXP —/—]":"NIVEL "+e.nivel+
                (e.xpMax!=null && e.xpMax>0 ? " [EXP "+(e.xp==null?0:e.xp)+"/"+e.xpMax+"]" : " [EXP —/—]"));
        int procurado=e.procurado==null?0:e.procurado;
        for (int i=1;i<=6;i++) vis(id("icorig_hud_star_"+i,"id"),i<=procurado);
        if(e.arma==null) { vis(R.id.icorig_hud_weapon,false);vis(R.id.icorig_hud_ammo,false);return; }
        int res=e.arma>=0 && e.arma<=46 ? id("icorig_weapon_"+e.arma,"drawable") : 0;
        ImageView imagem=root.findViewById(R.id.icorig_hud_weapon);
        if(res!=0 && res!=armaAnterior) { imagem.setImageResource(res);armaAnterior=res; }
        vis(R.id.icorig_hud_weapon,res!=0);
        boolean temMunicao=res!=0 && e.arma>=16 && e.arma<=43 && e.arma!=21 && e.municao!=null && e.municao>=0;
        String municao=temMunicao ? acoes.formatarMunicao(e.arma,e.municao) : null;
        vis(R.id.icorig_hud_ammo,municao!=null);
        if(municao!=null) text(R.id.icorig_hud_ammo,municao);
    }
    public void mostrar(boolean mostrar) { root.setVisibility(mostrar?View.VISIBLE:View.GONE); }
    public void remover() { if(root.getParent() instanceof ViewGroup) ((ViewGroup)root.getParent()).removeView(root); }
    private int id(String nome,String tipo) { return activity.getResources().getIdentifier(nome,tipo,activity.getPackageName()); }
    private void text(int id,String texto) { View v=root.findViewById(id); if(v instanceof TextView) ((TextView)v).setText(texto); }
    private void vis(int id,boolean on) { View v=root.findViewById(id);if(v!=null)v.setVisibility(on?View.VISIBLE:View.GONE); }
    private void barra(int id,int txt,Integer n) {
        View v=root.findViewById(id); int valor=n==null?-1:n;
        if(v instanceof ProgressBar) { ((ProgressBar)v).setMax(100);((ProgressBar)v).setProgress(Math.max(0,Math.min(100,valor))); }
        text(txt,valor<0?"—":Integer.toString(Math.min(100,valor)));
    }
}
