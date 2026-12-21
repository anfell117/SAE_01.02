import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Scanner;
public class R2D2SpeechToText {
    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String VOYELLES = "AÀEÉÈIOUYaàâeéèiîïoôuùy";
    private static final String PONCTUATION = ",;:.?!" ;
    private static final String CONSONNES_CHIFFRES = "BCÇDFGHJKLMNPQRSTVWXYZbcçdfgh'jklmnopqrstvwxyz0123456789" ;
    private static final String ALPHABET = CONSONNES_CHIFFRES + VOYELLES + PONCTUATION;
    private static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();
    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;


        public static void main(String[] args) {
            System.out.println("Entrez le nom du fichier à décoder (ex : message.wav) :");
            Scanner scanner = new Scanner(System.in);
            String fichier = scanner.next();

            double[] signal = StdAudio.read("wav/" + fichier);
            System.out.println(texteDuSon(signal));

        }

        /**
         * Traduit le signal audio en entrée en texte
         * @param signal le tableau des échantillons du signal audio
         * @return le texte décodé
         */
        private static String texteDuSon(double[] signal) {
            String texte = "";
            int debut = debutDuSon(signal, 0);
            while (debut < signal.length) {
                int fin = finDuSon(signal, debut);
                texte += symboleDuSon(signal, debut, fin);
                debut = debutDuSon(signal, fin);
                if (debut < signal.length && debut - fin > 2205) { // silence long = espace
                    texte += " ";
                }
            }
            return texte;
        }

        /**
         * Cherche le début du prochain son (premier échantillon non silencieux)
         * @param signal le signal audio
         * @param depart l'indice à partir duquel chercher
         * @return l'indice du début du son, signal.length s'il n'y en a plus
         */
        private static int debutDuSon(double[] signal, int depart) {
            int i = depart;
            while (i < signal.length && Math.abs(signal[i]) < 0.01) {
                i++;
            }
            return i;
        }

        /**
         * Cherche la fin du son commençant à l'indice donné
         * (début d'une suite de silence suffisamment longue)
         * @param signal le signal audio
         * @param debut l'indice de début du son
         * @return l'indice de fin du son
         */
        private static int finDuSon(double[] signal, int debut) {
            int nbSilence = 88;
            int silence = 0;
            for (int i = debut; i < signal.length; i++) {
                if (Math.abs(signal[i]) < 0.01) {
                    silence++;
                    if (silence == nbSilence) {
                        return i - nbSilence + 1;
                    }
                } else {
                    silence = 0;
                }
            }
            return signal.length;
        }

        /**
         * Détermine le symbole dont la fréquence est dominante dans le segment
         * @param signal le signal audio
         * @param debut indice de début du segment
         * @param fin indice de fin du segment
         * @return le symbole reconnu
         */
        private static char symboleDuSon(double[] signal, int debut, int fin) {
            char meilleur = '?';
            double meilleurScore = -1;
            for (int i = 0; i < ALPHABET.length(); i++) {
                double score = scoreFrequence(signal, debut, fin, FMIN + i * FREQUENCY_STEP);
                if (score > meilleurScore) {
                    meilleurScore = score;
                    meilleur = ALPHABET.charAt(i);
                }
            }
            return meilleur;
        }

        /**
         * Mesure la présence d'une fréquence donnée dans un segment du signal
         * @param signal le signal audio
         * @param debut indice de début du segment
         * @param fin indice de fin du segment
         * @param frequence la fréquence testée
         * @return le score (amplitude moyenne de la composante à cette fréquence)
         */
        private static double scoreFrequence(double[] signal, int debut, int fin, double frequence) {
            double somCos = 0;
            double somSin = 0;
            for (int i = debut; i < fin; i++) {
                double t = (double) (i - debut) / StdAudio.SAMPLE_RATE;
                double angle = 2 * Math.PI * frequence * t;
                somCos += signal[i] * Math.cos(angle);
                somSin += signal[i] * Math.sin(angle);
            }
            return Math.sqrt(somCos * somCos + somSin * somSin) / (fin - debut);
        }
    }