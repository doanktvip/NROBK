<div class="grid grid--2" style="gap: 18px; margin-bottom: 20px;">
    <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; flex-wrap: wrap; margin-bottom: 12px;">
            <div>
                <h2 class="card__title" style="margin-bottom: 6px;">Sự kiện (7 Sự kiện cố định)</h2>
                <?php if (!empty($activeEvent)): ?>
                    <span class="badge badge--gold">
                        Đang chạy: <?= e((string) ($activeEvent['title'] !== '' ? $activeEvent['title'] : $activeEvent['name'])) ?>
                        (<?= e((string) $activeEvent['name']) ?>)
                    </span>
                <?php else: ?>
                    <span class="badge badge--orange">Chế độ ngày thường (Không có sự kiện nào đang bật)</span>
                <?php endif; ?>
            </div>
            <div style="display: flex; gap: 8px; flex-wrap: wrap;">
                <?php if (!empty($activeEvent)): ?>
                    <form method="POST" action="<?= e(url('/admin/events/deactivate-all')) ?>" data-confirm="Tắt sự kiện hiện tại để đưa game về chế độ ngày thường?">
                        <?= \App\Core\Csrf::field() ?>
                        <button class="btn btn--ghost" type="submit" style="padding: 5px 10px; font-size: 0.8rem;">Tắt sự kiện (Về ngày thường)</button>
                    </form>
                <?php endif; ?>
                <form method="POST" action="<?= e(url('/admin/events/reset-points')) ?>" data-confirm="CẢNH BÁO: Thao tác này sẽ đưa điểm sự kiện (event_point) của TOÀN BỘ nhân vật trên server về 0 (cả online và trong DB). Bạn chắc chắn muốn thực hiện?">
                    <?= \App\Core\Csrf::field() ?>
                    <button class="btn btn--danger" type="submit" style="padding: 5px 10px; font-size: 0.8rem;">Reset điểm sự kiện về 0</button>
                </form>
            </div>
        </div>
        <?php if (empty($events)): ?>
            <p class="text-muted">Chưa có sự kiện nào.</p>
        <?php else: ?>
            <div class="table-wrap">
                <table class="table">
                    <tbody>
                        <?php foreach ($events as $ev): ?>
                            <?php
                            $evActive = (int) ($ev['active'] ?? 0) === 1;
                            $evTitle = trim((string) ($ev['title'] ?? ''));
                            $evName = (string) ($ev['name'] ?? '');
                            ?>
                            <tr>
                                <td>
                                    <strong><?= e($evTitle !== '' ? $evTitle : $evName) ?></strong>
                                    <div class="text-muted" style="font-size: 0.78rem;"><code><?= e($evName) ?></code></div>
                                </td>
                                <td>
                                    <span class="badge <?= $evActive ? 'badge--gold' : 'badge--orange' ?>">
                                        <?= $evActive ? 'Đang chạy' : 'Đang tắt' ?>
                                    </span>
                                </td>
                                <td style="text-align: right;">
                                    <form method="POST" action="<?= e(url('/admin/events/' . (int) $ev['id'] . '/toggle')) ?>"
                                          data-confirm="<?= e($evActive ? 'Tắt sự kiện này và đưa game về chế độ ngày thường?' : 'Bật sự kiện này? Mọi sự kiện khác đang chạy sẽ tự động tắt và đồng bộ tức thì sang Game Server.') ?>">
                                        <?= \App\Core\Csrf::field() ?>
                                        <button class="btn <?= $evActive ? 'btn--ghost' : 'btn--primary' ?>" type="submit" style="padding: 4px 10px; font-size: 0.78rem;">
                                            <?= $evActive ? 'Tắt' : 'Bật sự kiện này' ?>
                                        </button>
                                    </form>
                                </td>
                            </tr>
                        <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
        <?php endif; ?>
    </div>

    <div class="card">
        <h2 class="card__title">Thông báo (Notify)</h2>
        <form method="POST" action="<?= e(url('/admin/notifies')) ?>" style="display: grid; gap: 8px; margin-bottom: 14px;">
            <?= \App\Core\Csrf::field() ?>
            <input class="form-input" type="text" name="name" required placeholder="Tiêu đề thông báo...">
            <textarea class="form-input" name="content" rows="2" required placeholder="Nội dung thông báo..."></textarea>
            <div>
                <button class="btn btn--primary" type="submit">Thêm thông báo</button>
            </div>
        </form>
        <?php if (empty($notifies)): ?>
            <p class="text-muted">Chưa có thông báo nào.</p>
        <?php else: ?>
            <div class="table-wrap">
                <table class="table">
                    <tbody>
                        <?php foreach ($notifies as $nf): ?>
                            <tr>
                                <td><strong><?= e($nf['name']) ?></strong></td>
                                <td>
                                    <form method="POST" action="<?= e(url('/admin/notifies/' . (int) $nf['id'] . '/delete')) ?>" data-confirm="Xóa thông báo này?">
                                        <?= \App\Core\Csrf::field() ?>
                                        <button class="btn btn--danger" type="submit" style="padding: 4px 8px; font-size: 0.78rem;">Xóa</button>
                                    </form>
                                </td>
                            </tr>
                        <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
            <?= $notifyPaginator->render(url('/admin/content?page=' . $paginator->page()), 'npage') ?>
        <?php endif; ?>
    </div>
</div>

<div class="card">
    <h2 class="card__title">Bài viết Diễn đàn</h2>
    <?php if (empty($posts)): ?>
        <p class="text-muted">Chưa có bài viết nào.</p>
    <?php else: ?>
        <div class="table-wrap">
            <table class="table">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Tiêu đề</th>
                        <th>Tác giả</th>
                        <th>Trạng thái</th>
                        <th>Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <?php foreach ($posts as $p): ?>
                        <tr>
                            <td class="tabular">#<?= (int) $p['id'] ?></td>
                            <td>
                                <a href="<?= e(url('/forum/' . (int) $p['id'])) ?>" target="_blank" style="color: var(--accent-hover);">
                                    <?= e($p['tieude']) ?>
                                </a>
                                <?php if ((int) $p['ghimbai'] === 1): ?>
                                    <span class="badge badge--gold">Ghim</span>
                                <?php endif; ?>
                            </td>
                            <td><?= e($p['username']) ?></td>
                            <td><?= (int) $p['trangthai'] === 0 ? 'Công khai' : 'Đang ẩn' ?></td>
                            <td style="display: flex; gap: 6px;">
                                <form method="POST" action="<?= e(url('/admin/posts/' . (int) $p['id'] . '/pin')) ?>">
                                    <?= \App\Core\Csrf::field() ?>
                                    <button class="btn btn--ghost" type="submit" style="padding: 4px 8px; font-size: 0.78rem;">
                                        <?= (int) $p['ghimbai'] === 1 ? 'Bỏ ghim' : 'Ghim' ?>
                                    </button>
                                </form>
                                <form method="POST" action="<?= e(url('/admin/posts/' . (int) $p['id'] . '/status')) ?>">
                                    <?= \App\Core\Csrf::field() ?>
                                    <button class="btn btn--danger" type="submit" style="padding: 4px 8px; font-size: 0.78rem;">
                                        <?= (int) $p['trangthai'] === 0 ? 'Ẩn bài' : 'Hiện bài' ?>
                                    </button>
                                </form>
                            </td>
                        </tr>
                    <?php endforeach; ?>
                </tbody>
            </table>
        </div>
        <?= $paginator->render(url('/admin/content?npage=' . $notifyPaginator->page())) ?>
    <?php endif; ?>
</div>
