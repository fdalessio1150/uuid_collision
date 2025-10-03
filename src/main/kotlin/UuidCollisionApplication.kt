package br.com.poc

import com.github.javafaker.Faker
import java.io.File
import kotlinx.coroutines.*
import org.redisson.client.codec.StringCodec
import java.security.MessageDigest
import java.util.*

import org.slf4j.Logger
import org.slf4j.LoggerFactory

private val logger: Logger = LoggerFactory.getLogger("UuidCollisionApplication")

fun main() = runBlocking {
    // Funcao para gerar arquivos
    //generateFiles(1000000, "./files/large_file_2.csv")

    // Funcao para arquivos
    //val source = File("./files/large_file_2.csv")
    //splitCsvFile(source, linesPerChunk = 100_000, outputDirectory = "./chunks")

    // Funcao que insere no Redis
    val csvFiles = listOf(
        File("./files/large_file_1.csv")
    )

    val jobs = csvFiles.map { file ->
        launch(Dispatchers.IO) {
            file.useLines { lines ->
                var counter = 0
                for (line in lines.drop(1)) {
                    counter++
                    if (counter % 10000 == 0) {
                        logger.info("Processando linha: $counter")
                    }
                    val personEmail = fromLineToPersonEmail(line)
                    save(personEmail)
                }
            }
        }
    }

    jobs.joinAll()
}

fun md5Generator(email: String): ByteArray {
    return MessageDigest.getInstance("MD5").digest(email.toByteArray())
}

fun md5String(md5String: ByteArray): String {
    return md5String.joinToString("") { "%02x".format(it) }
}

fun fromLineToPersonEmail(line: String): PersonEmail {
    val values = line.split(",", limit = 4)
    val emailMd5 = md5Generator(values[3])

    return PersonEmail(
        UUID.fromString(values[0]),
        UUID.fromString(values[1]),
        UUID.fromString(values[2]),
        values[3],
        md5String(emailMd5),
        UUID.nameUUIDFromBytes(emailMd5)
    )
}

suspend fun save(personEmail: PersonEmail) {
    val redis = RedisConfig.client
    val email = personEmail.email

    val buckets = listOf(
        redis.getBucket<String>(personEmail.randomId.toString(), StringCodec()),
        redis.getBucket<String>(personEmail.emailId.toString(), StringCodec())
    )

    buckets.forEach { bucket ->
        val duplicate = bucket.setIfAbsent(email)
        if (!duplicate) {
            logger.info("Email já existente - emailId:${personEmail.emailId} emailMd5:${personEmail.emailMd5} email:$email")
            delay(10000L)
        }
    }
}

fun generateFiles(quantity: Int, filePathAndName: String) {
    val faker = Faker()
    File(filePathAndName).bufferedWriter().use { out ->
        out.write("uuid1,uuid2,uuid3,email\n")
        repeat(quantity) {
            val linha = "${UUID.randomUUID()},${UUID.randomUUID()},${UUID.randomUUID()},${faker.internet().emailAddress()}"
            out.write("$linha\n")
        }
    }
    logger.info("Arquivo gerado com sucesso: $filePathAndName")
}

fun splitCsvFile(
    sourceFile: File,
    linesPerChunk: Int,
    outputDirectory: String
) {
    val header = sourceFile.useLines { it.firstOrNull() ?: return }

    var lineCounter = 0
    var fileIndex = 1
    var currentWriter = File("$outputDirectory/part_$fileIndex.csv").bufferedWriter()
    currentWriter.write("$header\n")

    sourceFile.useLines { lines ->
        val iterator = lines.drop(1).iterator()

        while (iterator.hasNext()) {
            val line = iterator.next()
            lineCounter++
            currentWriter.write("$line\n")

            if (lineCounter % linesPerChunk == 0 && iterator.hasNext()) {
                currentWriter.close()
                fileIndex++
                currentWriter = File("$outputDirectory/part_$fileIndex.csv").bufferedWriter()
                currentWriter.write("$header\n")
            }
        }
    }

    currentWriter.close()
    println("Arquivos separados: $fileIndex arquivos gerados")
}
