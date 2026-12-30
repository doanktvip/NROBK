<?php

declare(strict_types=1);

namespace App\Services;

class PlayerJsonParser
{
    /**
     * Lấy chỉ số sức mạnh từ player.data_point (JSON Object key "power", fallback mảng cũ index [1]).
     */
    public static function extractPower(?string $dataPointJson): int
    {
        if ($dataPointJson === null || trim($dataPointJson) === '') {
            return 0;
        }

        $decoded = json_decode($dataPointJson, true);
        if (!is_array($decoded)) {
            return 0;
        }

        if (isset($decoded['power']) && is_numeric($decoded['power'])) {
            return max(0, (int) $decoded['power']);
        }
        if (isset($decoded[1]) && is_numeric($decoded[1])) {
            return max(0, (int) $decoded[1]);
        }

        return 0;
    }

    /**
     * Lấy sức mạnh đệ tử từ cột player.pet (JSON Object pet.point.power).
     */
    public static function extractPetPower(?string $petJson): int
    {
        if ($petJson === null || trim($petJson) === '' || trim($petJson) === '[]') {
            return 0;
        }

        $decoded = json_decode($petJson, true);
        if (!is_array($decoded)) {
            return 0;
        }

        if (isset($decoded['point']) && is_array($decoded['point']) && isset($decoded['point']['power']) && is_numeric($decoded['point']['power'])) {
            return max(0, (int) $decoded['point']['power']);
        }

        return 0;
    }

    /**
     * Trả về đường dẫn ảnh avatar tương ứng trong public/assets/img/avatar/.
     */
    public static function avatarPath(?int $gender, bool $isAdmin = false): string
    {
        if ($isAdmin) {
            return 'img/avatar/admin.gif';
        }

        return match ($gender) {
            0 => 'img/avatar/traidat.png',
            1 => 'img/avatar/namec.png',
            2 => 'img/avatar/xayda.png',
            default => 'img/avatar/vodanh.png',
        };
    }

    /**
     * Đếm số thành viên từ cột JSON clan.members.
     */
    public static function countClanMembers(?string $membersJson): int
    {
        if ($membersJson === null || trim($membersJson) === '' || trim($membersJson) === '[]') {
            return 0;
        }

        $decoded = json_decode($membersJson, true);
        return is_array($decoded) ? count($decoded) : 0;
    }

    public static function genderLabel(?int $gender): string
    {
        return match ($gender) {
            0 => 'Trái Đất',
            1 => 'Namếc',
            2 => 'Xayda',
            default => 'Chưa tạo nhân vật',
        };
    }
}
