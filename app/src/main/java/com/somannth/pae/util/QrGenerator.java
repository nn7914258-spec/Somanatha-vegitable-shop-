package com.somannth.pae.util;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates high-error-correction UPI payment QR code bitmaps using ZXing.
 */
public final class QrGenerator {

    private QrGenerator() {
    }

    public static String buildUpiIntent(String upiId, String amount, String paymentMessage) {
        StringBuilder sb = new StringBuilder();
        sb.append("upi://pay?pa=").append(Uri.encode(upiId.trim()));
        if (amount != null && !amount.trim().isEmpty()) {
            sb.append("&am=").append(Uri.encode(amount.trim()));
        }
        sb.append("&cu=INR");
        if (paymentMessage != null && !paymentMessage.trim().isEmpty()) {
            sb.append("&tn=").append(Uri.encode(paymentMessage.trim()));
        }
        return sb.toString();
    }

    public static Bitmap generateQrBitmap(String content, int sizePx, String hexColor) {
        int foregroundColor;
        try {
            foregroundColor = Color.parseColor(hexColor != null ? hexColor : "#000000");
        } catch (IllegalArgumentException e) {
            foregroundColor = Color.BLACK;
        }

        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

        QRCodeWriter writer = new QRCodeWriter();
        try {
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? foregroundColor : Color.WHITE;
                }
            }
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;
        } catch (WriterException e) {
            return null;
        }
    }
}
