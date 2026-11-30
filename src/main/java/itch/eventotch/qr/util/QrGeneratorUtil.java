package itch.eventotch.qr.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

public class QrGeneratorUtil {

	public static String generarBase64(String texto, int ancho, int alto) {
		try {
			QRCodeWriter qrCodeWriter = new QRCodeWriter();
			BitMatrix bitMatrix = qrCodeWriter.encode(texto, BarcodeFormat.QR_CODE, ancho, alto);

			ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
			MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
			byte[] pngData = pngOutputStream.toByteArray();

			// Retorna el string listo para poner en un <img src="...">
			return "data:image/png;base64," + Base64.getEncoder().encodeToString(pngData);
		} catch (WriterException | IOException e) {
			throw new RuntimeException("Error al generar la imagen QR", e);
		}
	}
}