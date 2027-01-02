<?php

declare(strict_types=1);

namespace App\Support;

final class EventCatalog
{
    /** @var array<string, string> */
    public const EVENT_CODES = [
        'luna_new_year' => 'Tết Nguyên Đán (luna_new_year)',
        'international_womens_day' => 'Quốc Tế Phụ Nữ (international_womens_day)',
        'hung_vuong' => 'Giỗ Tổ Hùng Vương (hung_vuong)',
        'national_holiday' => 'Mừng Đại Lễ 30/4 - 1/5 & 2/9 (national_holiday)',
        'trung_thu' => 'Trung Thu (trung_thu)',
        'halloween' => 'Lễ Hội Halloween (halloween)',
        'christ_mas' => 'Giáng Sinh Noel (christ_mas)',
    ];

    public static function isValidCode(?string $code): bool
    {
        return $code !== null && array_key_exists($code, self::EVENT_CODES);
    }

    public static function normalizeNullable(?string $raw): ?string
    {
        if ($raw === null) {
            return null;
        }
        $trimmed = trim($raw);
        if ($trimmed === '') {
            return null;
        }
        return array_key_exists($trimmed, self::EVENT_CODES) ? $trimmed : null;
    }

    public static function label(?string $code): string
    {
        if ($code === null || $code === '') {
            return 'Mặc định (quanh năm)';
        }
        return self::EVENT_CODES[$code] ?? $code;
    }
}
