
import java.awt.Font;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.invoke.VarHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class R2D2TextToSpeech {

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String ALPHABET =
            "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfgh'" +
                    "iîïjklmnoôöpqrstuùvwxyz0123456789.;?";
    private static final double FREQUENCY_STEP =
            (FMAX - FMIN) / ALPHABET.length();
    private static final String VOYELLES =
            "AÀEÉÈIOUYaàâeéèiîïoôuùy";
    private static final String PONCTUATION = ",;:.?!";

    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;


    public static void main(String[] args) throws IOException {
        String fichierEntree = null;
        String fichierSortie = null;
        boolean jouer = true;

        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("-f") && i + 1 < args.length) {
                fichierEntree = args[++i];
            } else if (args[i].equals("-o") && i + 1 < args.length) {
                fichierSortie = args[++i];
            } else if (args[i].equals("--no-play")) {
                jouer = false;
            } else {
                System.out.println("Option inconnue ou incomplète : "
                        + args[i]);
                return;
            }
        }

        String texte;

        if (fichierEntree != null) {
            texte = Files.readString(
                    Path.of(fichierEntree),
                    StandardCharsets.UTF_8
            );
        } else {
            System.out.println("Saisissez votre texte puis terminez "
                    + "avec Ctrl+Z et Entrée :");
            texte = new String(
                    System.in.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }

        double[] signal = sonDuTexte(texte);

        if (jouer) {
            StdAudio.play(signal);
        }

        if (fichierSortie != null) {
            StdAudio.save(fichierSortie, signal);
        }
    }


    /**
     * Traduit la chaine fournie en entrée en un tableau
     * d'échantillons représentant le signal audio.
     *
     * @param texte le texte à lire
     * @return le tableau des échantillons du signal audio
     */
    private static double[] sonDuTexte(String texte) {

        int taille = nombreEchantillons(DUREE_SILENCE_FINAL_MS);

        for (int i = 0; i < texte.length(); i++) {
            char symbole = texte.charAt(i);

            taille += nombreEchantillons(dureeSymboleMs(symbole));

            if (frequence(symbole) != 0
                    && i < texte.length() - 1
                    && frequence(texte.charAt(i + 1)) != 0) {

                taille += nombreEchantillons(
                        PAUSE_ENTRE_LETTRES_MS);
            }
        }

        double[] signal = new double[taille];
        int position = 0;

        for (int i = 0; i < texte.length(); i++) {
            char symbole = texte.charAt(i);
            double[] morceau = sonDuSymbole(symbole);

            System.arraycopy(
                    morceau, 0, signal, position, morceau.length);

            position += morceau.length;

            if (frequence(symbole) != 0
                    && i < texte.length() - 1
                    && frequence(texte.charAt(i + 1)) != 0) {

                position += nombreEchantillons(
                        PAUSE_ENTRE_LETTRES_MS);
            }
        }

        return signal;
    }

    /**
     * Génère le signal audio associé à un symbole prononçable.
     *
     * @param symbole le caractère à transformer
     * @return le tableau des échantillons du signal audio
     */
    private static double[] sonDuSymbole(char symbole) {

        int duree = dureeSymboleMs(symbole);
        double f = frequence(symbole);

        if (f == 0) {
            return new double[nombreEchantillons(duree)];
        }

        return sinus(f, duree);
    }

    /**
     * Calcule la durée audio du symbole en paramètre.
     *
     * @param symbole le caractère à analyser
     * @return la durée en millisecondes
     */
    private static int dureeSymboleMs(char symbole) {

        if (symbole == ' ') {
            return DUREE_ESPACE_MS;
        }

        if (PONCTUATION.indexOf(symbole) != -1) {
            return DUREE_PONCTUATION_MS;
        }

        if (VOYELLES.indexOf(symbole) != -1) {
            return DUREE_VOYELLE_MS;
        }

        if (ALPHABET.indexOf(symbole) != -1) {
            return DUREE_CONSONNE_CHIFFRE_MS;
        }

        return 0;
    }

    /**
     * Calcule la durée audio du texte en paramètre.
     *
     * @param texte le texte à analyser
     * @return la durée en millisecondes
     */
    private static int dureeDuTexteMs(String texte) {

        int dureeTotale = DUREE_SILENCE_FINAL_MS;

        for (int i = 0; i < texte.length(); i++) {
            char symbole = texte.charAt(i);

            dureeTotale += dureeSymboleMs(symbole);

            if (frequence(symbole) != 0
                    && i < texte.length() - 1
                    && frequence(texte.charAt(i + 1)) != 0) {

                dureeTotale += PAUSE_ENTRE_LETTRES_MS;
            }
        }

        return dureeTotale;
    }

    /**
     * Calcule la fréquence de la sinusoïde associée au symbole.
     *
     * @param symbole le caractère à analyser
     * @return la fréquence en Hz, ou 0 si le symbole n'est
     *         pas prononçable
     */
    private static double frequence(char symbole) {

        if (symbole == ' '
                || PONCTUATION.indexOf(symbole) != -1) {
            return 0;
        }

        int position = ALPHABET.indexOf(symbole);

        if (position == -1) {
            return 0;
        }

        int positionNeuf = ALPHABET.indexOf('9');

        return FMIN + position * FREQUENCY_STEP
                * ALPHABET.length() / positionNeuf;
    }

    /**
     * Génère un signal sinusoïdal pur.
     *
     * @param frequence la fréquence du son en Hz
     * @param dureeMs la durée du son en millisecondes
     * @return le tableau des échantillons
     */
    private static double[] sinus(double frequence, int dureeMs) {

        if (frequence <= 0 || dureeMs <= 0) {
            return new double[0];
        }

        int nombre = nombreEchantillons(dureeMs);
        double[] signal = new double[nombre];

        for (int i = 0; i < signal.length; i++) {
            signal[i] = 0.5 * Math.sin(
                    2.0 * Math.PI * frequence * i
                            / StdAudio.SAMPLE_RATE);
        }

        return signal;
    }

    /**
     * Convertit une durée en millisecondes en nombre d'échantillons.
     *
     * @param dureeMs la durée en millisecondes
     * @return le nombre d'échantillons correspondant
     */
    private static int nombreEchantillons(int dureeMs) {
        return (int) Math.round(
                dureeMs * StdAudio.SAMPLE_RATE / 1000.0);
    }

    /*************************************
     * Méthodes pour l'animation de R2D2 *
     *************************************/

    // Vous définirez ici les méthodes nécessaires pour l'animation de R2D2.
}
