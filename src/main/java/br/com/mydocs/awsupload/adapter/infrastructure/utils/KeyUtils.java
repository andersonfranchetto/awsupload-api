package br.com.mydocs.awsupload.adapter.infrastructure.utils;

import lombok.RequiredArgsConstructor;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public final class KeyUtils {

    private static final String FILES_PREFIX = "files";

    /**
     * Constrói a Key completa do S3 combinando o caminho base com o caminho do objeto/arquivo.
     *
     * @param directoryPath O caminho base (prefixo) do diretório S3. Ex: "escritorio/pdfs"
     * @param objectPath    O caminho do objeto relativo ao base, que pode ser o nome do arquivo
     *                      ou o webkitRelativePath (Ex: "subpasta/documento.pdf").
     * @return A Key S3 normalizada e completa. Ex: "escritorio/pdfs/subpasta/documento.pdf"
     */
    public static String buildKey(final String directoryPath, final String objectPath) {
        if (directoryPath == null || objectPath == null) {
            return "";
        }

        final String basePath = cleanPath(directoryPath);

        final String cleanObjectPath = sanitizeSegmentPath(objectPath);

        if (cleanObjectPath.isEmpty()) return basePath;

        return basePath + "/" + cleanObjectPath;
    }

    public static String buildImmutableKeyWithOriginalName(
            final String fileId,
            final String originalFileName,
            final String extension) {

        // Remove qualquer extensão acidental do fileId
        final String safeFileId = fileId.replaceAll("\\.[a-zA-Z0-9]+$", "");

        final String safeName = sanitizeFileName(
                FilenameUtils.getBaseName(originalFileName)
        );

        final String safeExt = normalizeExtension(
                FilenameUtils.getExtension(originalFileName)
        );

        return FILES_PREFIX + "/" +
                safeFileId.substring(0, 12) +
                "__" +
                safeName +
                safeExt;
    }

    private static String normalizeExtension(final String extension) {
        if (extension == null || extension.isBlank()) {
            return "";
        }

        return extension.startsWith(".")
                ? extension
                : "." + extension;
    }

    public static String sanitizeSegmentPath(final String objectPath) {
        if (objectPath.split("/").length < 2) return sanitizeString(objectPath);
        return Arrays.stream(cleanPath(objectPath).split("/"))
                .map(KeyUtils::sanitizeString)
                .collect(Collectors.joining("/"));
    }

    private static String sanitizeFileName(final String name) {
        if (name == null) {
            return "file";
        }
        return name
                .replaceAll("[^a-zA-Z0-9._-]", "_")
                .toLowerCase();
    }

    public static String sanitizeString(final String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace("&", "e")
                .replace("@", "at")
                .replaceAll("[^0-9a-zA-Z._ -]", "");
    }

    private static String cleanPath(final String path) {
        return path.replace("\\", "/")
                .replaceAll("/+", "/")
                .replaceAll("^/|/$", "");
    }
}

