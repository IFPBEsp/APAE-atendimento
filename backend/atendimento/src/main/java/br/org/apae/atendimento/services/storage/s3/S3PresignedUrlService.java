package br.org.apae.atendimento.services.storage.s3;

import br.org.apae.atendimento.exceptions.CloudStorageException;
import br.org.apae.atendimento.services.storage.PresignedUrlService;
import br.org.apae.atendimento.utils.StringSanitizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

@Service
@Profile("prod")
public class S3PresignedUrlService implements PresignedUrlService {
    private final S3Presigner s3Presigner;
    @Value("${bucket.name}")
    private String BUCKET_NAME;
    
    public S3PresignedUrlService(S3Presigner s3Presigner) {
        this.s3Presigner = s3Presigner;
    }

        @Override
    public String gerarUrlPreAssinada(String objectName) {
        return gerarUrlPreAssinada(objectName, null);
    }

    @Override
    @Cacheable(
            value = "presignedUrls",
            key = "'presigned:' + ':' + #objectName", 
            unless = "#result == null"
    )
    public String gerarUrlPreAssinada(String objectName, String nomeArquivo) {
        try {
            String filename = StringSanitizer.sanitizeFilename((nomeArquivo != null && !nomeArquivo.isBlank())
                    ? nomeArquivo
                    : (objectName.contains("/") ? objectName.substring(objectName.lastIndexOf('/') + 1) : objectName));

            GetObjectRequest.Builder requestBuilder = GetObjectRequest.builder()
                    .bucket(BUCKET_NAME)
                    .key(objectName)
                    .responseContentDisposition("inline; filename=\"" + filename + "\"");

            if (filename.toLowerCase().endsWith(".pdf")) {
                requestBuilder.responseContentType("application/pdf");
            }

            GetObjectRequest getObjectRequest = requestBuilder.build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .getObjectRequest(getObjectRequest)
                    .signatureDuration(Duration.ofHours(1))
                    .build();

            return s3Presigner.presignGetObject(presignRequest).url().toString();
        } catch (Exception e) {
            throw new CloudStorageException("Erro de comunicação com o armazenamento em nuvem ao gerar URL.", e);
        }
    }

    @CacheEvict(value = "presignedUrls", key = "'presigned:' + ':' + #objectName")
    public void evictUrlFromCache(String objectName) {
        // O corpo é vazio porque a remoção do cache é feita interceptada pela anotação @CacheEvict
    }
}