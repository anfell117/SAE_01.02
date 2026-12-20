
import java.awt.Font;
import java.awt.Color;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.invoke.VarHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class R2D2TextToSpeech {

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;

    private static final String VOYELLES =
            "AÀEÉÈIOUYaàâeéèiîïoôuùy";

    private static final String PONCTUATION = ",;:.?!";

    private static final String CONSONNES_CHIFFRES =
            "BCÇDFGHJKLMNPQRSTVWXYZbcçdfgh'jklmnopqrstvwxyz0123456789";

    private static final String ALPHABET =
            CONSONNES_CHIFFRES + VOYELLES;

    private static final double FREQUENCY_STEP =
            (FMAX - FMIN) / ALPHABET.length();

    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;


    public static void main(String[] args) throws IOException {
        Scanner scanner = new Scanner(System.in);
        String texte;
        String nomFichier = null;
        boolean lireFichier = false;

        // Lecture des options.
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("-f") && i + 1 < args.length) {
                nomFichier = args[++i];
                lireFichier = true;
            }
        }

        // Lecture du texte depuis un fichier ou le terminal.
        if (lireFichier) {
            texte = Files.readString(
                    Path.of(nomFichier), StandardCharsets.UTF_8);
        } else {
            System.out.println("Entrez le texte à prononcer :");
            texte = scanner.nextLine();
        }

        double[] signal = sonDuTexte(texte);

        System.out.println("Entrez le nom du fichier WAV souhaité :");
        String nomSortie = scanner.nextLine();

        if (!nomSortie.toLowerCase().endsWith(".wav")) {
            nomSortie += ".wav";
        }

        StdAudio.save(nomSortie, signal);

        System.out.println("Fichier WAV enregistré : " + nomSortie);

        // Lancement de l'animation et de la prononciation.
        animerR2D2(texte);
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

            if (frequence(symbole) != 0) {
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

            if (frequence(symbole) != 0) {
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

            if (frequence(symbole) != 0) {
                dureeTotale += PAUSE_ENTRE_LETTRES_MS;
            }
        }

        return dureeTotale;
    }

    /**
     * Calcule la fréquence de la sinusoïde associée au symbole.
     *
     * @param symbole le caractère à analyser
     * @return la fréquence en Hz, ou 0 si le symbole n'est pas prononçable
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

        return FMIN + position * FREQUENCY_STEP;
    }

    /**
     * Génère un signal sinusoïdal pur.
     *
     * @param frequence la fréquence du son en Hz
     * @param dureeMs   la durée du son en millisecondes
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

    /**
     * Dessine R2-D2 et affiche le caractère prononcé.
     *
     * @param texte         le texte complet
     * @param symbole       le caractère actuel
     * @param boucheOuverte indique si la bouche est ouverte
     */
    private static void dessinerR2D2(String texte, char symbole,
                                     boolean boucheOuverte) {

        StdDraw.clear(StdDraw.WHITE);

        // Corps du robot.
        StdDraw.setPenColor(StdDraw.BLUE);
        StdDraw.filledRectangle(0.5, 0.43, 0.20, 0.23);

        // Tête du robot.
        StdDraw.setPenColor(StdDraw.LIGHT_GRAY);
        StdDraw.filledRectangle(0.5, 0.73, 0.18, 0.12);

        // Yeux.
        StdDraw.setPenColor(StdDraw.BLUE);
        StdDraw.filledCircle(0.43, 0.75, 0.035);
        StdDraw.filledCircle(0.57, 0.75, 0.035);

        // Bouche.
        StdDraw.setPenColor(StdDraw.BLACK);

        if (boucheOuverte) {
            StdDraw.filledRectangle(0.5, 0.65, 0.06, 0.025);
        } else {
            StdDraw.line(0.44, 0.65, 0.56, 0.65);
        }

        // Affichage du texte.
        StdDraw.setFont(new Font("Arial", Font.PLAIN, 16));
        StdDraw.setPenColor(StdDraw.BLACK);
        StdDraw.text(0.5, 0.12, "Texte : " + texte);

        StdDraw.setFont(new Font("Arial", Font.BOLD, 22));
        StdDraw.text(0.5, 0.22, "R2-D2 prononce : " + symbole);

        StdDraw.show();
    }

    /**
     * Anime R2-D2 caractère par caractère.
     *
     * @param texte le texte à prononcer
     */

    private static void animerR2D2(String texte) {

        // Ouverture de la fenêtre après la saisie du texte.
        StdDraw.setCanvasSize(600, 400);
        StdDraw.setXscale(0, 1);
        StdDraw.setYscale(0, 1);
        StdDraw.enableDoubleBuffering();

        for (int i = 0; i < texte.length(); i++) {

            char symbole = texte.charAt(i);

            // Le robot ouvre la bouche.
            dessinerR2D2(texte, symbole, true);

            // Lecture du son du caractère.
            double[] morceau = sonDuSymbole(symbole);
            StdAudio.play(morceau);

            // Le robot ferme la bouche.
            dessinerR2D2(texte, symbole, false);

            // Pause après chaque symbole sonore.
            if (frequence(symbole) != 0) {
                StdAudio.play(
                        new double[nombreEchantillons(
                                PAUSE_ENTRE_LETTRES_MS)]);
            }
        }

        // Silence final.
        StdAudio.play(
                new double[nombreEchantillons(DUREE_SILENCE_FINAL_MS)]);
    }

}