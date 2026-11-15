package edu.hitsz.basic;

import edu.hitsz.aircraft.AceEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.item.BloodItem;
import edu.hitsz.item.BombItem;
import edu.hitsz.item.FireItem;
import edu.hitsz.item.FreezeItem;
import edu.hitsz.item.SuperFireItem;

import java.util.HashMap;
import java.util.Map;

/** 精灵使用原始素材尺寸作为逻辑尺寸，碰撞检测无需加载图片。 */
public enum Sprite {
    HERO(HeroAircraft.class, 100, 83),
    MOB(MobEnemy.class, 75, 50),
    ELITE(EliteEnemy.class, 105, 68),
    ELITE_PLUS(ElitePlusEnemy.class, 105, 68),
    ACE(AceEnemy.class, 100, 83),
    BOSS(BossEnemy.class, 300, 200),
    HERO_BULLET(HeroBullet.class, 10, 25),
    ENEMY_BULLET(EnemyBullet.class, 10, 18),
    BLOOD(BloodItem.class, 33, 30),
    BOMB(BombItem.class, 34, 34),
    FIRE(FireItem.class, 35, 33),
    SUPER_FIRE(SuperFireItem.class, 34, 34),
    FREEZE(FreezeItem.class, 35, 35);

    private static final Map<Class<?>, Sprite> BY_TYPE = new HashMap<>();

    static {
        for (Sprite sprite : values()) {
            BY_TYPE.put(sprite.type, sprite);
        }
    }

    private final Class<? extends AbstractFlyingObject> type;
    private final int width;
    private final int height;

    Sprite(Class<? extends AbstractFlyingObject> type, int width, int height) {
        this.type = type;
        this.width = width;
        this.height = height;
    }

    static Sprite forType(Class<?> type) {
        Class<?> currentType = type;
        while (currentType != null) {
            Sprite sprite = BY_TYPE.get(currentType);
            if (sprite != null) {
                return sprite;
            }
            currentType = currentType.getSuperclass();
        }
        throw new IllegalArgumentException("未配置精灵尺寸 " + type.getName());
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
