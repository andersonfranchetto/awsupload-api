package br.com.mydocs.awsupload.adapter.infrastructure.utils;

public final class FilenameUtils {

    private FilenameUtils() {
        // utility class
    }

    /**
     * Retorna o nome do arquivo sem extensão.
     * Ex:
     *  - "arquivo.pdf"        -> "arquivo"
     *  - "arquivo.pdf.12"     -> "arquivo.pdf"
     *  - "pasta/a.b.c.docx"   -> "a.b.c"
     */
    public static String getBaseName(final String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }

        final String name = stripPath(filename);

        final int lastDot = name.lastIndexOf('.');
        if (lastDot == -1) {
            return name;
        }

        return name.substring(0, lastDot);
    }

    /**
     * Retorna a extensão do arquivo (sem ponto).
     * Ex:
     *  - "arquivo.pdf"        -> "pdf"
     *  - "arquivo.pdf.12"     -> "12"
     *  - "arquivo"            -> ""
     */
    public static String getExtension(final String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }

        final String name = stripPath(filename);

        final int lastDot = name.lastIndexOf('.');
        if (lastDot == -1 || lastDot == name.length() - 1) {
            return "";
        }

        return name.substring(lastDot + 1);
    }

    /**
     * Remove qualquer path do nome do arquivo.
     * Ex:
     *  - "a/b/c/arquivo.pdf" -> "arquivo.pdf"
     */
    private static String stripPath(final String filename) {
        return filename
                .replace("\\", "/")
                .substring(filename.lastIndexOf('/') + 1);
    }
}
