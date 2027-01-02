<?php

declare(strict_types=1);

namespace App\Controllers\Admin;

use App\Core\Controller;
use App\Core\Flash;
use App\Core\Logger;
use App\Core\Paginator;
use App\Core\Request;
use App\Repositories\Admin\AdminContentRepository;
use App\Services\Admin\AdminAuditService;
use App\Services\Admin\GameSyncQueue;
use App\Services\GameServerBridge;

class AdminContentController extends Controller
{
    public function index(): void
    {
        $notifyPage   = max(1, (int) Request::query('npage', 1));
        $postPage     = max(1, (int) Request::query('page', 1));

        $notifyPerPage = max(1, (int) config('pagination.admin_notifies_per_page', 5));
        $postPerPage   = max(1, (int) config('pagination.admin_posts_per_page', 15));

        $eventData  = AdminContentRepository::paginateEvents(1, 20);
        $notifyData = AdminContentRepository::paginateNotifies($notifyPage, $notifyPerPage);
        $postData   = AdminContentRepository::paginatePosts($postPage, $postPerPage);

        $activeEvent = null;
        foreach ($eventData['items'] as $ev) {
            if ((int) ($ev['active'] ?? 0) === 1) {
                $activeEvent = $ev;
                break;
            }
        }

        $this->view('admin/content/index', [
            'title'           => 'Nội dung và Diễn đàn',
            'events'          => $eventData['items'],
            'activeEvent'     => $activeEvent,
            'notifies'        => $notifyData['items'],
            'notifyPaginator' => new Paginator($notifyData['total'], $notifyPage, $notifyPerPage),
            'posts'           => $postData['items'],
            'paginator'       => new Paginator($postData['total'], $postPage, $postPerPage),
        ], 'layouts/admin');
    }

    public function toggleEvent(string $id): void
    {
        $eventId = ctype_digit($id) ? (int) $id : 0;
        if ($eventId <= 0) {
            Flash::error('ID sự kiện không hợp lệ.');
            $this->redirect('/admin/content');
            return;
        }
        $result = AdminContentRepository::toggleEvent($eventId);
        if (!$result['found']) {
            Flash::error('Không tìm thấy sự kiện.');
            $this->redirect('/admin/content');
            return;
        }
        $admin = (string) (auth()['username'] ?? '');
        AdminAuditService::record('event.toggle', 'event', $eventId, [
            'name' => $result['name'],
            'active' => $result['active'],
        ]);
        $sync = GameSyncQueue::syncImmediateOrQueue('events', $admin, [], ['event_id' => $eventId]);
        $statusText = $result['active']
            ? 'Đã bật sự kiện "' . $result['title'] . '" (tự tắt các sự kiện khác).'
            : 'Đã tắt sự kiện "' . $result['title'] . '" (quay về chế độ ngày thường).';
        Flash::success($statusText . ' (' . $sync['message'] . ')');
        $this->redirect('/admin/content');
    }

    public function deactivateAllEvents(): void
    {
        $admin = (string) (auth()['username'] ?? '');
        AdminContentRepository::deactivateAllEvents();
        AdminAuditService::record('event.deactivate_all', 'event', 0);
        $sync = GameSyncQueue::syncImmediateOrQueue('events', $admin);
        Flash::success('Đã tắt toàn bộ sự kiện (về chế độ ngày thường). (' . $sync['message'] . ')');
        $this->redirect('/admin/content');
    }

    public function resetEventPoints(): void
    {
        $bridge = GameServerBridge::broadcastAllActiveServers('/api/admin/events/reset-points', []);
        AdminAuditService::record('event.reset_points', 'event', 0, ['synced' => (bool) ($bridge['synced'] ?? false)]);
        if (!empty($bridge['synced'])) {
            Flash::success('Đã reset điểm sự kiện về 0 cho toàn bộ nhân vật (online & DB). (' . (string) ($bridge['message'] ?? 'OK') . ')');
        } else {
            $affected = AdminContentRepository::resetAllEventPointsInDb();
            Flash::success("Java Server đang offline — đã reset trực tiếp điểm sự kiện trong DB ({$affected} bản ghi cập nhật).");
        }
        $this->redirect('/admin/content');
    }

    public function storeNotify(): void
    {
        $name    = trim((string) Request::post('name', ''));
        $content = trim((string) Request::post('content', ''));
        if ($name === '' || $content === '') {
            Flash::error('Vui lòng nhập đầy đủ tiêu đề và nội dung thông báo.');
            $this->redirect('/admin/content');
            return;
        }

        AdminContentRepository::createNotify($name, $content);
        Logger::info('Admin thêm thông báo', ['name' => $name, 'admin' => auth()['username'] ?? '']);
        $sync = GameSyncQueue::syncOrQueue('notifies', (string) (auth()['username'] ?? ''));
        if ((int) Request::post('broadcast_now', 0) === 1) {
            GameServerBridge::broadcastAllActiveServers('/api/admin/broadcast', [
                'mode'    => 'ticker',
                'message' => $name . ': ' . $content,
            ]);
        }
        Flash::success('Đã thêm thông báo mới. (' . $sync['message'] . ')');
        $this->redirect('/admin/content');
    }

    public function deleteNotify(string $id): void
    {
        $notifyId = ctype_digit($id) ? (int) $id : 0;
        if ($notifyId > 0 && AdminContentRepository::deleteNotify($notifyId)) {
            AdminAuditService::record('content.delete', 'notify', $notifyId);
            $sync = GameSyncQueue::syncOrQueue('notifies', (string) (auth()['username'] ?? ''), [], ['notify_id' => $notifyId]);
            Flash::success('Đã xóa thông báo. (' . $sync['message'] . ')');
        }
        $this->redirect('/admin/content');
    }

    public function togglePostStatus(string $id): void
    {
        $postId = ctype_digit($id) ? (int) $id : 0;
        if ($postId > 0 && AdminContentRepository::togglePostStatus($postId)) {
            Flash::success('Đã cập nhật trạng thái hiển thị bài viết.');
        }
        $this->redirect('/admin/content');
    }

    public function togglePostPin(string $id): void
    {
        $postId = ctype_digit($id) ? (int) $id : 0;
        if ($postId > 0 && AdminContentRepository::togglePostPin($postId)) {
            Flash::success('Đã cập nhật trạng thái ghim bài viết.');
        }
        $this->redirect('/admin/content');
    }
}
