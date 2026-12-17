import java.awt.Font;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.invoke.VarHandle;
public class SpeechToText {
    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String ALPHABET = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'" +
            "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    private static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();
    private static final String VOYELLES = "AÀEÉÈIOUYaàâeéèiîïoôuùy";
    private static final String PONCTUATION = ",;:.?!" ;
    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;


    public static void main(String[] var0) {
        if (var0.length != 1) {
            System.out.println("Usage : java R2D2SpeechToText fichier.wav");
        } else {
            double[] var1 = StdAudio.read(var0[0]);
            System.out.println(texteDuSon(var1));
        }
    }

    private static String texteDuSon(double[] var0) {
        String var1 = "";

        int var4;
        for(int var2 = debutDuSon(var0, 0); var2 < var0.length; var2 = var4) {
            int var3 = finDuSon(var0, var2);
            var1 = var1 + symboleDominant(var0, var2, var3);
            var4 = debutDuSon(var0, var3);
            if (var4 < var0.length) {
                double var5 = (double)(var4 - var3) * (double)1000.0F / (double)44100.0F - (double)5.0F;
                if (var5 > (double)25.0F) {
                    var1 = var1 + " ";
                }
            }
        }

        return var1;
    }

    private static int debutDuSon(double[] var0, int var1) {
        int var2;
        for(var2 = var1; var2 < var0.length && Math.abs(var0[var2]) < 0.01; ++var2) {
        }

        return var2;
    }

    private static int finDuSon(double[] var0, int var1) {
        byte var2 = 88;
        int var3 = 0;

        for(int var4 = var1; var4 < var0.length; ++var4) {
            if (Math.abs(var0[var4]) < 0.01) {
                ++var3;
                if (var3 == var2) {
                    return var4 - var2 + 1;
                }
            } else {
                var3 = 0;
            }
        }

        return var0.length;
    }

    private static char symboleDominant(double[] var0, int var1, int var2) {
        char var3 = '?';
        double var4 = (double)-1.0F;

        for(int var6 = 0; var6 < "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'iîïjklmnoôöpqrstuùvwxyz0123456789.;?".length(); ++var6) {
            char var7 = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'iîïjklmnoôöpqrstuùvwxyz0123456789.;?".charAt(var6);
            if (",;:.?!".indexOf(var7) == -1) {
                double var8 = scoreFrequence(var0, var1, var2, (double)150.0F + (double)var6 * FREQUENCY_STEP);
                if (var8 > var4) {
                    var4 = var8;
                    var3 = var7;
                }
            }
        }

        return var3;
    }

    private static double scoreFrequence(double[] var0, int var1, int var2, double var3) {
        double var5 = (double)0.0F;
        double var7 = (double)0.0F;

        for(int var9 = var1; var9 < var2; ++var9) {
            double var10 = (double)(var9 - var1) / (double)44100.0F;
            double var12 = (Math.PI * 2D) * var3 * var10;
            var5 += var0[var9] * Math.cos(var12);
            var7 += var0[var9] * Math.sin(var12);
        }

        return Math.sqrt(var5 * var5 + var7 * var7) / (double)(var2 - var1);
    }
}