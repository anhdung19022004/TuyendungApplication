import math, pathlib
from PIL import Image, ImageDraw, ImageFont

OUT = pathlib.Path(__file__).parent / 'img'
F = ImageFont.truetype(r'C:\Windows\Fonts\arial.ttf', 26)
FB = ImageFont.truetype(r'C:\Windows\Fonts\arialbd.ttf', 26)
FS = ImageFont.truetype(r'C:\Windows\Fonts\arial.ttf', 22)
K = (25, 35, 55)
FILL = (234, 242, 248)


class D:
    def __init__(s, w, h):
        s.im = Image.new('RGB', (w, h), 'white')
        s.d = ImageDraw.Draw(s.im)

    def text(s, x, y, t, f=F, anchor='mm'):
        lines = t.split('\n')
        lh = f.size + 6
        y0 = y - lh * (len(lines) - 1) / 2
        for i, l in enumerate(lines):
            s.d.text((x, y0 + i * lh), l, font=f, fill=K, anchor=anchor)

    def box(s, x, y, w, h, t='', fill=FILL, r=8, f=F):
        s.d.rounded_rectangle([x, y, x + w, y + h], r, fill=fill, outline=K, width=2)
        if t:
            s.text(x + w / 2, y + h / 2, t, f)

    def cls(s, x, y, w, name, rows):
        h = 44 + 30 * len(rows) + 10
        s.d.rectangle([x, y, x + w, y + h], fill='white', outline=K, width=2)
        s.d.rectangle([x, y, x + w, y + 44], fill=FILL, outline=K, width=2)
        s.text(x + w / 2, y + 22, name, FB)
        for i, row in enumerate(rows):
            s.d.text((x + 12, y + 52 + 30 * i), row, font=FS, fill=K)

    def ellipse(s, cx, cy, t, w=360, h=84):
        s.d.ellipse([cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2], fill=FILL, outline=K, width=2)
        s.text(cx, cy, t, FS)

    def actor(s, x, y, name):
        d = s.d
        d.ellipse([x - 18, y - 70, x + 18, y - 34], outline=K, width=3)
        for a, b in [((x, y - 34), (x, y + 14)), ((x - 30, y - 16), (x + 30, y - 16)),
                     ((x, y + 14), (x - 24, y + 52)), ((x, y + 14), (x + 24, y + 52))]:
            d.line([a, b], fill=K, width=3)
        s.text(x, y + 80, name, FB)

    def line(s, pts, arrow=False, dashed=False, label='', lpos=None, f=FS):
        for a, b in zip(pts, pts[1:]):
            if dashed:
                n = int(math.dist(a, b) // 18) or 1
                for i in range(n):
                    p = [(a[k] + (b[k] - a[k]) * i / n) for k in (0, 1)]
                    q = [(a[k] + (b[k] - a[k]) * (i + .6) / n) for k in (0, 1)]
                    s.d.line([tuple(p), tuple(q)], fill=K, width=2)
            else:
                s.d.line([a, b], fill=K, width=2)
        if arrow:
            a, b = pts[-2], pts[-1]
            ang = math.atan2(b[1] - a[1], b[0] - a[0])
            s.d.polygon([b] + [(b[0] - 18 * math.cos(ang + d), b[1] - 18 * math.sin(ang + d)) for d in (.4, -.4)], fill=K)
        if label:
            x, y = lpos or ((pts[0][0] + pts[1][0]) / 2, (pts[0][1] + pts[1][1]) / 2 - 18)
            box = s.d.textbbox((x, y), label, font=f, anchor='mm')
            s.d.rectangle(box, fill='white')
            s.d.text((x, y), label, font=f, fill=K, anchor='mm')

    def save(s, name):
        s.im.save(OUT / (name + '.png'))


def usecase(name, actor, cases, system):
    h = 130 + 112 * len(cases)
    d = D(1200, h)
    d.d.rectangle([420, 20, 1150, h - 20], outline=K, width=2)
    d.text(785, 55, system, FB)
    d.actor(170, h / 2 - 20, actor)
    for i, c in enumerate(cases):
        y = 140 + 112 * i
        d.line([(215, h / 2 - 30), (565, y)])
        d.ellipse(785, y, c, 440, 86)
    d.save(name)


# Use case tổng quát
d = D(1600, 1180)
d.d.rectangle([380, 20, 1220, 1160], outline=K, width=2)
d.text(800, 55, 'Hệ thống tuyển dụng trực tuyến', FB)
cases = ['Đăng ký, đăng nhập,\nkhôi phục mật khẩu', 'Tìm kiếm và xem\ntin tuyển dụng', 'Quản lý hồ sơ cá nhân và CV',
         'Ứng tuyển và theo dõi hồ sơ', 'Hỏi đáp dưới tin tuyển dụng', 'Quản lý hồ sơ công ty\nvà tin tuyển dụng',
         'Xử lý hồ sơ và\nhẹn phỏng vấn', 'Duyệt tin tuyển dụng', 'Khóa, mở khóa tài khoản']
ys = [130 + 118 * i for i in range(9)]
for c, y in zip(cases, ys):
    d.ellipse(800, y, c, 470, 92)
actors = {'Khách': (150, 230), 'Ứng viên': (150, 560), 'Nhà tuyển dụng': (1440, 560), 'Quản trị viên': (1440, 1000)}
links = {'Khách': [0, 1], 'Ứng viên': [0, 1, 2, 3, 4], 'Nhà tuyển dụng': [0, 4, 5, 6], 'Quản trị viên': [0, 7, 8]}
for n, (x, y) in actors.items():
    d.actor(x, y, n)
    for i in links[n]:
        d.line([(x + (45 if x < 800 else -45), y - 20), (800 + (-235 if x < 800 else 235), ys[i])])
d.save('uc_tongquat')

usecase('uc_ungvien', 'Ứng viên', ['Cập nhật thông tin cá nhân, ảnh', 'Tải CV lên', 'Lưu tin tuyển dụng', 'Nộp đơn ứng tuyển',
        'Rút đơn ứng tuyển', 'Theo dõi phản hồi của công ty', 'Xác nhận hoặc từ chối phỏng vấn', 'Đặt câu hỏi cho công ty'],
        'Phân hệ ứng viên')
usecase('uc_ntd', 'Nhà tuyển dụng', ['Cập nhật hồ sơ, ảnh công ty', 'Đăng tin tuyển dụng', 'Sửa, đóng tin', 'Xem hồ sơ ứng viên, tải CV',
        'Chuyển trạng thái đơn', 'Đặt, đổi lịch phỏng vấn', 'Trả lời câu hỏi của ứng viên'], 'Phân hệ nhà tuyển dụng')
usecase('uc_admin', 'Quản trị viên', ['Xem danh sách tin chờ duyệt', 'Duyệt hoặc từ chối tin', 'Xem danh sách tài khoản',
        'Khóa, mở khóa tài khoản', 'Xóa bình luận'], 'Phân hệ quản trị')

# Quy trình nghiệp vụ (làn bơi)
d = D(1500, 1500)
lanes = ['Nhà tuyển dụng', 'Quản trị viên', 'Ứng viên']
for i, n in enumerate(lanes):
    d.d.rectangle([i * 500 + 5, 5, i * 500 + 500, 1495], outline=K, width=2)
    d.text(i * 500 + 250, 40, n, FB)
    d.d.line([i * 500 + 5, 75, i * 500 + 500, 75], fill=K, width=2)
def act(lane, y, t):
    d.box(lane * 500 + 70, y, 360, 84, t, r=28, f=FS)
    return (lane * 500 + 250, y, y + 84)
def link(a, b, label=''):
    if a[0] == b[0]:
        d.line([(a[0], a[2]), (b[0], b[1])], True, label=label)
    else:
        m = (a[2] + b[1]) / 2
        d.line([(a[0], a[2]), (a[0], m), (b[0], m), (b[0], b[1])], True, label=label, lpos=((a[0] + b[0]) / 2, m - 16))
d.d.ellipse([232, 100, 268, 136], fill=K)
s1 = act(0, 180, 'Tạo hồ sơ công ty\nvà đăng tin')
d.line([(250, 136), (250, 180)], True)
s2 = act(1, 310, 'Kiểm duyệt tin')
link(s1, s2)
s3 = act(2, 450, 'Tìm tin phù hợp')
link(s2, s3, 'tin được duyệt')
s4 = act(2, 590, 'Chọn CV và nộp đơn')
link(s3, s4)
s5 = act(0, 730, 'Xem hồ sơ, tải CV')
link(s4, s5)
s6 = act(0, 870, 'Chuyển sang xem xét,\nđặt lịch phỏng vấn')
link(s5, s6)
s7 = act(2, 1010, 'Xác nhận tham gia')
link(s6, s7)
s8 = act(0, 1150, 'Nhận hoặc từ chối')
link(s7, s8)
s9 = act(2, 1290, 'Xem kết quả')
link(s8, s9)
d.line([(1250, 1374), (1250, 1420)], True)
d.d.ellipse([1232, 1422, 1268, 1458], outline=K, width=3)
d.d.ellipse([1240, 1430, 1260, 1450], fill=K)
d.save('quytrinh')

# Trạng thái đơn
d = D(1500, 760)
pos = {'SUBMITTED\n(Đã nộp)': (150, 300), 'REVIEWING\n(Đang xem xét)': (620, 300), 'ACCEPTED\n(Được nhận)': (1140, 100),
       'REJECTED\n(Bị từ chối)': (1140, 300), 'WITHDRAWN\n(Đã rút)': (620, 600)}
for t, (x, y) in pos.items():
    d.box(x, y, 260, 100, t, r=20)
d.d.ellipse([20, 330, 60, 370], fill=K)
d.line([(60, 350), (150, 350)], True)
d.line([(410, 350), (620, 350)], True, label='xem xét')
d.line([(880, 330), (1140, 160)], True, label='nhận')
d.line([(880, 350), (1140, 350)], True, label='từ chối')
d.line([(280, 300), (280, 40), (1420, 40), (1420, 350), (1400, 350)], True, label='từ chối', lpos=(700, 40))
d.line([(750, 400), (750, 600)], True, label='rút đơn', lpos=(750, 500))
d.line([(280, 400), (280, 650), (620, 650)], True, label='rút đơn', lpos=(440, 650))
d.save('tt_don')

# Trạng thái tin
d = D(1500, 620)
for t, x, y in [('PENDING\n(Chờ duyệt)', 200, 100), ('OPEN\n(Đang mở)', 720, 100), ('REJECTED\n(Bị từ chối)', 200, 420),
                ('CLOSED\n(Đã đóng)', 1200, 100)]:
    d.box(x, y, 260, 100, t, r=20)
d.d.ellipse([40, 130, 80, 170], fill=K)
d.line([(80, 150), (200, 150)], True)
d.line([(460, 130), (720, 130)], True, label='duyệt')
d.line([(720, 180), (460, 180)], True, label='sửa tin', lpos=(590, 205))
d.line([(330, 200), (330, 420)], True, label='từ chối', lpos=(330, 310))
d.line([(980, 150), (1200, 150)], True, label='đóng tin')
d.save('tt_tin')

# Kiến trúc
d = D(1400, 1150)
d.box(450, 20, 500, 90, 'Trình duyệt web\n(HTML, CSS)')
d.d.rectangle([60, 190, 1340, 930], outline=K, width=3)
d.text(700, 225, 'Ứng dụng Spring Boot (máy chủ Tomcat nhúng)', FB)
layers = [(270, 'Spring Security: xác thực, phân quyền, chống CSRF, lọc tài khoản bị khóa'),
          (390, 'Tầng trình bày: Controller  +  khuôn mẫu Thymeleaf (View)'),
          (540, 'Tầng nghiệp vụ: Service'),
          (690, 'Tầng truy cập dữ liệu: Repository (Spring Data JPA, Hibernate)'),
          (820, 'Mô hình miền: Entity')]
for y, t in layers:
    d.box(140, y, 1120, 80, t)
for a, b in [(110, 270), (350, 390), (470, 540), (620, 690)]:
    d.line([(700, a), (700, b)], True)
d.box(140, 1020, 340, 100, 'PostgreSQL', (237, 245, 242))
d.box(530, 1020, 340, 100, 'Thư mục uploads\n(CV, ảnh)', (237, 245, 242))
d.box(920, 1020, 340, 100, 'Máy chủ SMTP\n(tùy chọn)', (247, 245, 239))
for x in (310, 700, 1090):
    d.line([(x, 930), (x, 1020)], True)
d.save('kientruc')

# Biểu đồ gói
d = D(1500, 900)
def pkg(x, y, w, h, name, items):
    d.d.rectangle([x, y, x + 180, y + 40], fill=FILL, outline=K, width=2)
    d.text(x + 90, y + 20, name, FB)
    d.box(x, y + 40, w, h, items, 'white', 0, FS)
pkg(560, 20, 380, 130, 'config', 'SecurityConfig, LockedAccountFilter\nAdminInitializer\nDemo...Initializer')
pkg(40, 300, 380, 160, 'controller', 'Home, Auth, Password,\nAccount, Candidate,\nEmployer, Admin,\nComment, CompanyImage')
pkg(560, 300, 380, 160, 'service', 'User, Job, Application,\nResume, Interview,\nComment, Company,\nAvatar, PasswordReset...')
pkg(1080, 300, 380, 160, 'repository', 'UserRepository\nJobRepository\nApplicationRepository\n...')
pkg(300, 650, 380, 100, 'dto', 'RegisterForm, JobForm,\nCompanyForm, ProfileForm')
pkg(1080, 650, 380, 160, 'entity', 'User, Company, Job,\nResume, Application,\nInterview, Comment...')
d.line([(420, 420), (560, 420)], True, True)
d.line([(940, 420), (1080, 420)], True, True)
d.line([(1270, 500), (1270, 650)], True, True)
d.line([(750, 500), (750, 580), (1150, 580), (1150, 650)], True, True)
d.line([(230, 500), (230, 700), (300, 700)], True, True)
d.line([(750, 190), (750, 300)], True, True)
d.save('goi')

# ERD / lớp thực thể
d = D(2000, 1720)
T = {
    'users': (760, 30, ['id (PK)', 'email (UQ), password', 'full_name, phone, role', 'birth_date, gender, address', 'education, experience, about', 'avatar_file, enabled']),
    'companies': (40, 30, ['id (PK)', 'owner_id (FK, UQ)', 'name, address', 'description', 'facilities, benefits']),
    'company_images': (40, 380, ['id (PK)', 'company_id (FK)', 'file_name']),
    'jobs': (40, 640, ['id (PK)', 'company_id (FK)', 'title, category, location', 'description, requirements', 'skills, highlight', 'salary_min, salary_max', 'deadline, created_at', 'views, status']),
    'applications': (760, 700, ['id (PK)', 'candidate_id (FK)', 'job_id (FK)', 'resume_id (FK)', 'status, applied_at, version']),
    'resumes': (1480, 30, ['id (PK)', 'candidate_id (FK)', 'file_name, storage_path', 'uploaded_at']),
    'password_reset_tokens': (1480, 330, ['id (PK)', 'user_id (FK)', 'token_hash (UQ)', 'expires_at']),
    'saved_jobs': (1480, 620, ['id (PK)', 'candidate_id (FK)', 'job_id (FK)']),
    'comments': (40, 1220, ['id (PK)', 'job_id (FK)', 'author_id (FK)', 'parent_id (FK)', 'content, created_at']),
    'interviews': (760, 1220, ['id (PK)', 'application_id (FK, UQ)', 'starts_at, place, note', 'response']),
    'application_history': (1480, 1220, ['id (PK)', 'application_id (FK)', 'changed_by_id (FK)', 'old_status, new_status', 'note, changed_at']),
}
for n, (x, y, rows) in T.items():
    d.cls(x, y, 440, n, rows)
def rel(pts, a='1', b='N'):
    d.line(pts)
    for p, q, t in [(pts[0], pts[1], a), (pts[-1], pts[-2], b)]:
        ang = math.atan2(q[1] - p[1], q[0] - p[0])
        d.text(p[0] + 30 * math.cos(ang) + 14, p[1] + 30 * math.sin(ang) - 14, t, FB)
rel([(760, 100), (480, 100)], '1', '1')
rel([(260, 224), (260, 380)])
rel([(40, 180), (15, 180), (15, 760), (40, 760)])
rel([(480, 780), (760, 780)])
rel([(980, 264), (980, 700)])
rel([(1200, 120), (1480, 120)])
rel([(1200, 240), (1340, 240), (1340, 420), (1480, 420)])
rel([(1200, 170), (1400, 170), (1400, 700), (1480, 700)])
rel([(1700, 214), (1700, 260), (1270, 260), (1270, 800), (1200, 800)])
rel([(980, 904), (980, 1220)], '1', '1')
rel([(1150, 904), (1150, 1120), (1700, 1120), (1700, 1220)])
rel([(260, 934), (260, 1220)])
rel([(400, 934), (400, 1050), (1600, 1050), (1600, 776)])
d.text(1000, 1650, 'Các khóa ngoại trỏ tới users từ comments.author_id và application_history.changed_by_id được lược bớt đường nối cho dễ đọc.', FS)
d.save('erd')

# Lớp nghiệp vụ ứng tuyển
d = D(1600, 900)
d.cls(30, 30, 480, 'CandidateController', ['+ apply(jobId, resumeId)', '+ withdraw(id)', '+ applications(model)', '+ upload(file)'])
d.cls(560, 30, 500, 'ApplicationService', ['+ apply(email, jobId, resumeId)', '+ withdraw(id, email)', '+ changeStatus(id, owner, next)', '- move(application, next, email)', '- record(application, old, by)'])
d.cls(1110, 30, 460, 'ApplicationRepository', ['+ existsByCandidateEmailAndJobId()', '+ findByIdAndCandidateEmail()', '+ countPerJob()'])
d.cls(30, 500, 480, 'EmployerController', ['+ status(id, next)', '+ scheduleInterview(id, ...)', '+ candidates(view)'])
d.cls(560, 500, 500, '«entity» Application', ['- candidate: User', '- job: Job', '- resume: Resume', '- status: ApplicationStatus', '- version: long'])
d.cls(1110, 500, 460, '«enum» ApplicationStatus', ['SUBMITTED, REVIEWING', 'ACCEPTED, REJECTED, WITHDRAWN', '+ canChangeTo(next): boolean', '+ label(), companyResponse()'])
d.line([(510, 120), (560, 120)], True, True)
d.line([(1060, 120), (1110, 120)], True, True)
d.line([(270, 500), (270, 400), (600, 400), (600, 254)], True, True)
d.line([(810, 254), (810, 500)], True, True)
d.line([(1060, 600), (1110, 600)], True)
d.save('lop')


def sequence(name, parts, msgs):
    w = 330
    W, H = w * len(parts), 170 + 84 * len(msgs)
    d = D(W, H)
    for i, p in enumerate(parts):
        x = w * i + w / 2
        d.box(x - 140, 20, 280, 72, p, f=FS)
        d.line([(x, 92), (x, H - 20)], dashed=True)
    for j, (a, b, t) in enumerate(msgs):
        y = 160 + 84 * j
        xa, xb = w * a + w / 2, w * b + w / 2
        ret = t.startswith('<')
        t = t.lstrip('<')
        if a == b:
            d.line([(xa, y - 22), (xa + 60, y - 22), (xa + 60, y + 14), (xa, y + 14)], True)
            d.d.text((xa + 70, y - 4), t, font=FS, fill=K, anchor='lm')
        else:
            d.line([(xa, y), (xb, y)], True, ret)
            box = d.d.textbbox(((xa + xb) / 2, y - 18), t, font=FS, anchor='mm')
            d.d.rectangle(box, fill='white')
            d.text((xa + xb) / 2, y - 18, t, FS)
    d.save(name)


sequence('tq_ungtuyen', ['Ứng viên', 'CandidateController', 'ApplicationService', 'Repository', 'PostgreSQL'], [
    (0, 1, 'Chọn CV, bấm Ứng tuyển'), (1, 2, 'apply(email, jobId, resumeId)'), (2, 3, 'tìm tin đang mở, CV của tôi'),
    (3, 4, 'SELECT'), (4, 2, '<dữ liệu'), (2, 3, 'đã ứng tuyển chưa?'), (2, 3, 'save(đơn, lịch sử)'), (3, 4, 'INSERT'),
    (2, 1, '<thành công'), (1, 0, '<chuyển hướng, báo kết quả')])
sequence('tq_phongvan', ['Nhà tuyển dụng', 'EmployerController', 'InterviewService', 'ApplicationService', 'Repository'], [
    (0, 1, 'Nhập thời gian, địa điểm'), (1, 2, 'schedule(...)'), (2, 4, 'tìm đơn thuộc công ty'), (2, 2, 'kiểm tra dữ liệu'),
    (2, 3, 'changeStatus(REVIEWING)'), (3, 4, 'lưu trạng thái, lịch sử'), (2, 4, 'save(lịch phỏng vấn)'),
    (2, 1, '<thành công'), (1, 0, '<hiển thị danh sách')])
sequence('tq_matkhau', ['Người dùng', 'PasswordController', 'PasswordResetService', 'Repository', 'Email / console'], [
    (0, 1, 'Nhập email'), (1, 2, 'request(email)'), (2, 3, 'tìm tài khoản'), (2, 2, 'sinh mã, băm SHA-256'),
    (2, 3, 'lưu mã băm, hạn 30 phút'), (2, 4, 'gửi link'), (1, 0, '<thông báo chung'), (0, 1, 'Mở link, nhập mật khẩu mới'),
    (1, 2, 'reset(token, mật khẩu)'), (2, 3, 'kiểm tra, cập nhật, xóa mã')])
