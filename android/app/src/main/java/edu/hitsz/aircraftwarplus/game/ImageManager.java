package edu.hitsz.aircraftwarplus.game;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.SparseArray;

/** 按原始像素尺寸加载游戏图片，每个资源只解码一次。 */
final class ImageManager {
    private final Resources resources;
    private final SparseArray<Bitmap> images = new SparseArray<>();

    ImageManager(Resources resources) {
        this.resources = resources;
    }

    Bitmap load(int resourceId) {
        Bitmap image = images.get(resourceId);
        if (image == null) {
            image = BitmapFactory.decodeResource(resources, resourceId);
            if (image == null) {
                throw new IllegalArgumentException("无法加载游戏图片 " + resourceId);
            }
            images.put(resourceId, image);
        }
        return image;
    }
}
