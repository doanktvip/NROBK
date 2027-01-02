<?php

declare(strict_types=1);

namespace App\Repositories\Admin;

use App\Core\Database;
use App\Core\FileCache;
use App\Core\Logger;
use PDO;

class AdminContentRepository
{
    /** @return array{items: array<int, array<string, mixed>>, total: int} */
    public static function paginateEvents(int $page, int $perPage = 10): array
    {
        $pdo = Database::getInstance();
        $page = max(1, $page);
        $perPage = max(10, min(50, $perPage));
        $offset = ($page - 1) * $perPage;

        $total = (int) $pdo->query('SELECT COUNT(*) FROM event')->fetchColumn();
        $stmt = $pdo->prepare('SELECT id, name, title, is_active AS active FROM event ORDER BY id ASC LIMIT :limit OFFSET :offset');
        $stmt->bindValue(':limit', $perPage, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        return [
            'items' => $stmt->fetchAll() ?: [],
            'total' => $total,
        ];
    }

    /**
     * Bật/tắt sự kiện theo cơ chế độc quyền (chỉ tối đa 1 sự kiện bật tại 1 thời điểm).
     * @return array{found: bool, active: bool, name: string, title: string}
     */
    public static function toggleEvent(int $id): array
    {
        $pdo = Database::getInstance();
        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare('SELECT id, name, title, is_active FROM event WHERE id = ? LIMIT 1');
            $stmt->execute([$id]);
            $row = $stmt->fetch(PDO::FETCH_ASSOC);
            if (!$row) {
                $pdo->rollBack();
                return ['found' => false, 'active' => false, 'name' => '', 'title' => ''];
            }

            $wasActive = (int) ($row['is_active'] ?? 0) === 1;
            if ($wasActive) {
                $upd = $pdo->prepare('UPDATE event SET is_active = 0 WHERE id = ?');
                $upd->execute([$id]);
                $nowActive = false;
            } else {
                $pdo->exec('UPDATE event SET is_active = 0');
                $upd = $pdo->prepare('UPDATE event SET is_active = 1 WHERE id = ?');
                $upd->execute([$id]);
                $nowActive = true;
            }

            $pdo->commit();
            (new FileCache())->forget('home:events');

            $name = (string) ($row['name'] ?? '');
            $title = trim((string) ($row['title'] ?? ''));
            return [
                'found' => true,
                'active' => $nowActive,
                'name' => $name,
                'title' => $title !== '' ? $title : $name,
            ];
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function deactivateAllEvents(): void
    {
        $pdo = Database::getInstance();
        $pdo->exec('UPDATE event SET is_active = 0');
        (new FileCache())->forget('home:events');
    }

    public static function resetAllEventPointsInDb(): int
    {
        $affected = 0;
        foreach (Database::getServers() as $sv) {
            $svId = (int) ($sv['id'] ?? 0);
            if ($svId <= 0) {
                continue;
            }
            try {
                $svPdo = Database::serverConnection($svId);
                $count = $svPdo->exec('UPDATE player SET event_point = 0');
                if ($count !== false) {
                    $affected += (int) $count;
                }
            } catch (\Throwable $e) {
                Logger::warning("resetAllEventPointsInDb failed on server #{$svId}: " . $e->getMessage());
            }
        }
        return $affected;
    }

    /** @return array{items: array<int, array<string, mixed>>, total: int} */
    public static function paginateNotifies(int $page, int $perPage = 5): array
    {
        $pdo = Database::getInstance();
        $page = max(1, $page);
        $perPage = max(1, min(50, $perPage));
        $offset = ($page - 1) * $perPage;

        $total = (int) $pdo->query('SELECT COUNT(*) FROM notify')->fetchColumn();
        $stmt = $pdo->prepare('SELECT id, name, text AS content FROM notify ORDER BY id DESC LIMIT :limit OFFSET :offset');
        $stmt->bindValue(':limit', $perPage, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        return [
            'items' => $stmt->fetchAll() ?: [],
            'total' => $total,
        ];
    }

    public static function createNotify(string $name, string $content): void
    {
        $pdo = Database::getInstance();
        $stmt = $pdo->prepare('INSERT INTO notify (name, text) VALUES (?, ?)');
        $stmt->execute([$name, $content]);
        (new \App\Core\FileCache())->forget('home:notifies');
    }

    public static function deleteNotify(int $id): bool
    {
        $pdo = Database::getInstance();
        $stmt = $pdo->prepare('DELETE FROM notify WHERE id = ?');
        $stmt->execute([$id]);
        (new \App\Core\FileCache())->forget('home:notifies');

        return $stmt->rowCount() > 0;
    }

    /** @return array{items: array<int, array<string, mixed>>, total: int} */
    public static function paginatePosts(int $page, int $perPage = 15): array
    {
        $pdo = Database::getInstance();
        $page = max(1, $page);
        $perPage = max(1, min(50, $perPage));
        $offset = ($page - 1) * $perPage;

        $total = (int) $pdo->query('SELECT COUNT(*) FROM posts')->fetchColumn();
        $stmt = $pdo->prepare(
            'SELECT p.id, p.tieude, p.theloai, p.ghimbai, p.trangthai, p.likes, p.created_at, a.username
             FROM posts p
             INNER JOIN account a ON a.id = p.account_id
             ORDER BY p.id DESC
             LIMIT ? OFFSET ?'
        );
        $stmt->bindValue(1, $perPage, PDO::PARAM_INT);
        $stmt->bindValue(2, $offset, PDO::PARAM_INT);
        $stmt->execute();

        return [
            'items' => $stmt->fetchAll() ?: [],
            'total' => $total,
        ];
    }

    public static function togglePostStatus(int $id): bool
    {
        $pdo = Database::getInstance();
        $stmt = $pdo->prepare('UPDATE posts SET trangthai = IF(trangthai = 0, -1, 0) WHERE id = ?');
        $stmt->execute([$id]);

        return $stmt->rowCount() > 0;
    }

    public static function togglePostPin(int $id): bool
    {
        $pdo = Database::getInstance();
        $stmt = $pdo->prepare('UPDATE posts SET ghimbai = IF(ghimbai = 1, 0, 1) WHERE id = ?');
        $stmt->execute([$id]);

        return $stmt->rowCount() > 0;
    }
}
