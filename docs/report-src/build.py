import sys, copy, pathlib
import docx
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
from docx.shared import Cm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.enum.table import WD_TABLE_ALIGNMENT
from PIL import Image

HERE = pathlib.Path(__file__).parent
TEMPLATE, OUTPUT, PROJECT = sys.argv[1], sys.argv[2], pathlib.Path(sys.argv[3])
TITLE1, TITLE2 = 'Xây dựng hệ thống', 'tuyển dụng trực tuyến'

doc = docx.Document(TEMPLATE)
body = doc.element.body
els = list(body.iterchildren())

# ---------- Bìa ----------
def set_text(el, text):
    ts = list(el.iter(qn('w:t')))
    ts[0].text = text
    for t in ts[1:]:
        t.text = ''
for i, t in {7: 'ĐỒ ÁN 2', 8: TITLE1, 9: TITLE2, 10: '………………………………', 11: 'MSSV: ……………………',
             12: 'Email: ………………………………', 13: 'Chương trình đào tạo: ………………………'}.items():
    set_text(els[i], t)
repl = {'PGS. ': '………………………', 'TS. ': '', 'Phạm Văn ABC': '', 'Bộ môn': 'Khoa', 'Abc abc abc abc abc abc abc abc abc': '………………………',
        'Viện': 'Trường', 'Abcb': 'Công nghệ Thông tin và Truyền thông', 'dbdbd': '', 'HÀ NỘI, 6/2018': 'HÀ NỘI, 01/2027'}
for t in els[19].iter(qn('w:t')):
    if t.text in repl:
        t.text = repl[t.text]
    elif t.text == 'Chữ ký của GVHD':
        t.text = 'Chữ ký của GVHD'

bullet_num = copy.deepcopy(els[247].find('.//' + qn('w:numPr')))
front_break = els[49]      # đoạn chứa sectPr của phần đầu
final_sect = els[-1]
for el in els[20:-1]:
    if el is not front_break:
        body.remove(el)
for t in list(front_break.iter(qn('w:t'))):
    t.text = ''

cursor = [front_break]     # nội dung đầu được chèn trước đoạn ngắt phần
def place(el):
    cursor[0].addprevious(el)

def para(text='', style='Normal', align=None, bold=False, italic=False, size=None):
    p = doc.add_paragraph(style=style)
    if text:
        r = p.add_run(text)
        r.bold, r.italic = bold or None, italic or None
        if size:
            r.font.size = Pt(size)
    if align is not None:
        p.alignment = align
    place(p._p)
    return p

def page_break():
    p = para()
    p.add_run().add_break(WD_BREAK.PAGE)

def title(text, toc=False):
    p = para(text, align=WD_ALIGN_PARAGRAPH.CENTER, bold=True, size=16)
    p.paragraph_format.space_after = Pt(18)
    p.paragraph_format.first_line_indent = 0
    if toc:
        o = OxmlElement('w:outlineLvl'); o.set(qn('w:val'), '0')
        p._p.get_or_add_pPr().append(o)

def field(p, instr, result):
    def char(kind):
        r = p.add_run(); c = OxmlElement('w:fldChar'); c.set(qn('w:fldCharType'), kind); r._r.append(c)
    char('begin')
    r = p.add_run(); i = OxmlElement('w:instrText'); i.set(qn('xml:space'), 'preserve'); i.text = ' %s ' % instr; r._r.append(i)
    char('separate')
    p.add_run(result)
    char('end')

chapter = [0]
count = {'Hình': 0, 'Bảng': 0}
def h1(t):
    if chapter[0]:
        page_break_before = True
    else:
        page_break_before = False
    chapter[0] += 1
    count['Hình'] = count['Bảng'] = 0
    p = para(t.upper(), 'Heading 1')
    p.paragraph_format.page_break_before = page_break_before
def h2(t): para(t, 'Heading 2').paragraph_format.keep_with_next = True
def h3(t): para(t, 'Heading 3').paragraph_format.keep_with_next = True

def text(*blocks):
    for b in blocks:
        para(b, align=WD_ALIGN_PARAGRAPH.JUSTIFY)

def bullets(*items):
    for it in items:
        p = para(it, 'List Paragraph', align=WD_ALIGN_PARAGRAPH.JUSTIFY)
        p._p.get_or_add_pPr().insert(1, copy.deepcopy(bullet_num))

def next_no(kind):
    count[kind] += 1
    return '%d.%d' % (chapter[0], count[kind])

def caption(kind, label):
    next_no(kind)
    p = para(style='Caption', align=WD_ALIGN_PARAGRAPH.CENTER)
    p.add_run(kind + ' ')
    field(p, 'STYLEREF 1 \\s', str(chapter[0]))
    p.add_run('.')
    field(p, 'SEQ %s \\* ARABIC \\s 1' % kind, str(count[kind]))
    p.add_run(' ' + label)
    return p

def figure(name, label, width=15.0, max_h=19.0):
    path = HERE / 'img' / (name + '.png')
    w, h = Image.open(path).size
    width = min(width, max_h * w / h)
    p = para(align=WD_ALIGN_PARAGRAPH.CENTER)
    p.paragraph_format.first_line_indent = 0
    p.paragraph_format.keep_with_next = True
    p.paragraph_format.line_spacing = 1.0
    p.add_run().add_picture(str(path), width=Cm(width))
    caption('Hình', label)

def table(label, rows, widths, header=True):
    cap = caption('Bảng', label)
    cap.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=len(rows), cols=len(rows[0]))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    borders = OxmlElement('w:tblBorders')
    for side in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        e = OxmlElement('w:' + side)
        for k, v in (('val', 'single'), ('sz', '4'), ('space', '0'), ('color', '555555')):
            e.set(qn('w:' + k), v)
        borders.append(e)
    t._tbl.tblPr.append(borders)
    for i, row in enumerate(rows):
        tr = t.rows[i]._tr.get_or_add_trPr()
        tr.append(OxmlElement('w:cantSplit'))
        if i == 0 and header:
            tr.append(OxmlElement('w:tblHeader'))
        for j, value in enumerate(row):
            c = t.cell(i, j)
            c.width = Cm(widths[j])
            p = c.paragraphs[0]
            p.style = doc.styles['Normal']
            pf = p.paragraph_format
            pf.first_line_indent, pf.space_before, pf.space_after, pf.line_spacing = 0, Pt(2), Pt(2), 1.0
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            r = p.add_run(value)
            r.font.size = Pt(12)
            if i == 0 and header:
                r.bold = True
                sh = OxmlElement('w:shd'); sh.set(qn('w:val'), 'clear'); sh.set(qn('w:fill'), 'DCE8F2')
                c._tc.get_or_add_tcPr().append(sh)
    if len(rows) <= 14:
        for row in t.rows[:-1]:
            for c in row.cells:
                c.paragraphs[0].paragraph_format.keep_with_next = True
    place(t._tbl)
    para().paragraph_format.space_after = 0

def usecase(name, actor, pre, main, alt, post):
    table('Đặc tả use case ' + name, [
        ['Mục', 'Nội dung'], ['Tên use case', name], ['Tác nhân', actor], ['Tiền điều kiện', pre],
        ['Luồng chính', main], ['Luồng thay thế, ngoại lệ', alt], ['Hậu điều kiện', post]], [4.0, 11.0])

# ================= PHẦN ĐẦU =================
title('LỜI CẢM ƠN')
docx.text.paragraph.Paragraph(cursor[0].getprevious(), doc._body).paragraph_format.page_break_before = True
text('Em xin chân thành cảm ơn giảng viên hướng dẫn …………………… đã định hướng và góp ý cho em trong quá trình thực hiện đồ án. '
     'Em cũng cảm ơn các thầy cô Trường Công nghệ Thông tin và Truyền thông, Đại học Bách khoa Hà Nội, đã trang bị cho em kiến thức '
     'nền tảng về lập trình, cơ sở dữ liệu và công nghệ phần mềm, là cơ sở để em hoàn thành đề tài này. Cuối cùng, em cảm ơn gia đình '
     'và bạn bè đã động viên em. Do thời gian và kinh nghiệm còn hạn chế, đồ án không tránh khỏi thiếu sót, em rất '
     'mong nhận được ý kiến đóng góp của thầy cô.')
page_break()
title('TÓM TẮT NỘI DUNG ĐỒ ÁN')
text('Tuyển dụng trực tuyến giúp nhà tuyển dụng tiếp cận ứng viên rộng hơn và giúp người tìm việc so sánh nhiều cơ hội tại một nơi. '
     'Đồ án xây dựng một hệ thống web tuyển dụng với bốn nhóm người dùng: khách, ứng viên, nhà tuyển dụng và quản trị viên. '
     'Hệ thống cho phép doanh nghiệp đăng tin, quản trị viên kiểm duyệt, ứng viên tìm việc và nộp CV, hai bên theo dõi trạng thái hồ sơ, '
     'hẹn lịch phỏng vấn và hỏi đáp ngay dưới tin tuyển dụng.',
     'Hệ thống được phát triển theo kiến trúc phân tầng trên nền Spring Boot, giao diện dựng phía máy chủ bằng Thymeleaf, dữ liệu lưu '
     'trong PostgreSQL. Các vấn đề về an toàn được chú ý gồm phân quyền theo vai trò, băm mật khẩu, chống giả mạo yêu cầu, kiểm tra nội '
     'dung file tải lên và giới hạn quyền xem CV.',
     'Kết quả là một ứng dụng chạy được trên máy cục bộ, đáp ứng các chức năng cốt lõi đã đặt ra và được kiểm tra bằng 11 kiểm thử tự '
     'động. Hướng phát triển gồm đối chiếu CV với yêu cầu công việc, gửi thông báo và triển khai lên máy chủ công khai.')
p = para('Sinh viên thực hiện', align=WD_ALIGN_PARAGRAPH.RIGHT)
para('(Ký và ghi rõ họ tên)', align=WD_ALIGN_PARAGRAPH.RIGHT, italic=True)
page_break()
title('MỤC LỤC')
field(para(), 'TOC \\o "1-3" \\h \\z \\u', 'Bấm F9 để cập nhật mục lục')
page_break()
title('DANH MỤC HÌNH VẼ')
field(para(), 'TOC \\h \\z \\c "Hình"', 'Bấm F9 để cập nhật')
page_break()
title('DANH MỤC BẢNG BIỂU')
field(para(), 'TOC \\h \\z \\c "Bảng"', 'Bấm F9 để cập nhật')
page_break()
title('DANH MỤC THUẬT NGỮ VÀ TỪ VIẾT TẮT')
rows = [['Thuật ngữ', 'Ý nghĩa'], ['CRUD', 'Thêm, đọc, sửa, xóa dữ liệu (Create, Read, Update, Delete)'],
        ['CSRF', 'Giả mạo yêu cầu từ trang khác (Cross-Site Request Forgery)'], ['CSS', 'Ngôn ngữ định dạng trang web (Cascading Style Sheets)'],
        ['CV', 'Sơ yếu lý lịch nghề nghiệp (Curriculum Vitae)'], ['DTO', 'Đối tượng truyền dữ liệu (Data Transfer Object)'],
        ['ERD', 'Biểu đồ thực thể - liên kết (Entity Relationship Diagram)'], ['HTML', 'Ngôn ngữ đánh dấu siêu văn bản'],
        ['HTTP', 'Giao thức truyền tải siêu văn bản'], ['JPA', 'Đặc tả ánh xạ đối tượng - quan hệ của Jakarta (Jakarta Persistence API)'],
        ['MVC', 'Mô hình Model - View - Controller'], ['ORM', 'Ánh xạ đối tượng - quan hệ (Object Relational Mapping)'],
        ['SMTP', 'Giao thức gửi thư điện tử (Simple Mail Transfer Protocol)'], ['SQL', 'Ngôn ngữ truy vấn có cấu trúc']]
t = doc.add_table(rows=len(rows), cols=2)
for i, row in enumerate(rows):
    for j, v in enumerate(row):
        c = t.cell(i, j); c.width = Cm([3.5, 11.5][j])
        c.paragraphs[0].paragraph_format.first_line_indent = 0
        r = c.paragraphs[0].add_run(v); r.bold = (i == 0) or None
place(t._tbl)

# ================= CÁC CHƯƠNG =================
cursor[0] = final_sect

h1('Giới thiệu đề tài')
h2('Đặt vấn đề')
text('Tìm việc và tuyển người là nhu cầu thường xuyên của người lao động và doanh nghiệp. Với cách làm truyền thống, doanh nghiệp đăng '
     'tin rải rác trên mạng xã hội, nhận CV qua thư điện tử và tự ghi chép kết quả. Ứng viên sau khi gửi hồ sơ thường không biết hồ sơ '
     'đã được xem hay chưa, còn người tuyển dụng dễ bỏ sót hồ sơ khi số lượng tăng lên.',
     'Một hệ thống tuyển dụng tập trung giải quyết các bất cập trên: tin tuyển dụng được trình bày theo cùng một cấu trúc nên dễ lọc và '
     'so sánh; mỗi hồ sơ có trạng thái rõ ràng và lịch sử thay đổi; việc hẹn phỏng vấn và giải đáp thắc mắc diễn ra ngay trong hệ thống. '
     'Ngoài ra, tin tuyển dụng cần được kiểm duyệt trước khi công khai để hạn chế tin sai sự thật.',
     'Từ nhu cầu đó, em chọn đề tài "Xây dựng hệ thống tuyển dụng trực tuyến" nhằm vận dụng kiến thức phân tích, thiết kế và lập trình '
     'web vào một bài toán quen thuộc, có quy trình nghiệp vụ đủ phong phú.')
h2('Mục tiêu và phạm vi đề tài')
text('Mục tiêu của đồ án là xây dựng một ứng dụng web hoàn chỉnh hỗ trợ quy trình tuyển dụng từ lúc đăng tin đến lúc có kết quả ứng tuyển. Cụ thể:')
bullets('Khách xem được tin tuyển dụng và lọc theo vị trí, khu vực, kỹ năng, từ khóa.',
        'Ứng viên quản lý hồ sơ cá nhân và CV, nộp đơn, theo dõi phản hồi, xác nhận lịch phỏng vấn, lưu tin và đặt câu hỏi.',
        'Nhà tuyển dụng quản lý hồ sơ công ty, đăng tin, xem và xử lý hồ sơ, hẹn phỏng vấn, trả lời câu hỏi.',
        'Quản trị viên duyệt tin, khóa hoặc mở khóa tài khoản, xóa bình luận vi phạm.')
text('Phạm vi đồ án là ứng dụng web chạy trên trình duyệt máy tính, triển khai trên máy cục bộ. Đồ án chưa bao gồm ứng dụng di động, '
     'thanh toán trực tuyến, gợi ý việc làm hay đối chiếu CV tự động. Dữ liệu công ty và ứng viên dùng để minh họa đều là dữ liệu giả.')
h2('Định hướng giải pháp')
text('Hệ thống được xây dựng dưới dạng một ứng dụng duy nhất (monolithic) theo kiến trúc phân tầng. Cách này phù hợp với đồ án do một '
     'người thực hiện trong thời gian ngắn: dễ phát triển, dễ kiểm thử và dễ chạy thử. Máy chủ dùng Spring Boot, giao diện được dựng '
     'phía máy chủ bằng Thymeleaf, dữ liệu lưu trong PostgreSQL, xác thực bằng phiên đăng nhập (session). Phần lõi (tài khoản, đăng tin, '
     'duyệt tin, tìm việc, ứng tuyển) được làm trước, sau đó mới bổ sung các chức năng mở rộng như phỏng vấn, hỏi đáp, việc đã lưu.')
h2('Bố cục đồ án')
text('Phần còn lại của báo cáo được tổ chức như sau. Chương 2 khảo sát hiện trạng và phân tích yêu cầu. Chương 3 trình bày công nghệ sử '
     'dụng và lý do lựa chọn. Chương 4 phân tích và thiết kế hệ thống. Chương 5 mô tả việc xây dựng, kết quả và kiểm thử. Chương 6 trình '
     'bày các giải pháp đáng chú ý. Chương 7 kết luận và nêu hướng phát triển.')

h1('Khảo sát và phân tích yêu cầu')
h2('Khảo sát hiện trạng')
text('Tại Việt Nam đã có nhiều trang tuyển dụng như TopCV, VietnamWorks hay ITviec. Các trang này cho phép tìm kiếm việc làm, tạo hoặc '
     'tải CV và nộp đơn trực tuyến, đồng thời cung cấp công cụ đăng tin cho doanh nghiệp. Đây là những hệ thống lớn, nhiều chức năng, '
     'trong đó có các dịch vụ trả phí cho nhà tuyển dụng.',
     'Bên cạnh đó, nhiều doanh nghiệp nhỏ vẫn đăng tin trên mạng xã hội và nhận hồ sơ qua thư điện tử. Bảng dưới so sánh cách làm này '
     'với hệ thống mà đồ án hướng tới.')
table('So sánh cách tuyển dụng thủ công và hệ thống đề xuất', [
    ['Tiêu chí', 'Mạng xã hội, thư điện tử', 'Hệ thống đề xuất'],
    ['Tìm kiếm, lọc tin', 'Khó lọc theo tiêu chí', 'Lọc theo vị trí, khu vực, kỹ năng'],
    ['Kiểm duyệt tin', 'Phụ thuộc từng nhóm', 'Quản trị viên duyệt trước khi công khai'],
    ['Theo dõi hồ sơ', 'Không có trạng thái', 'Trạng thái và lịch sử rõ ràng'],
    ['Lưu trữ CV', 'Rải rác trong hộp thư', 'Lưu tập trung, kiểm soát quyền xem'],
    ['Hẹn phỏng vấn', 'Trao đổi qua tin nhắn', 'Đặt lịch và xác nhận trong hệ thống']], [4.0, 5.0, 6.0])
h2('Tổng quan chức năng')
h3('Biểu đồ use case tổng quát')
text('Hệ thống có bốn tác nhân. Khách là người chưa đăng nhập, chỉ xem tin và đăng ký. Ứng viên và nhà tuyển dụng là hai tác nhân '
     'chính của nghiệp vụ. Quản trị viên bảo đảm nội dung và tài khoản hợp lệ. Tài khoản quản trị được tạo sẵn khi khởi động hệ thống, '
     'không đăng ký được từ giao diện.')
figure('uc_tongquat', 'Biểu đồ use case tổng quát')
h3('Biểu đồ use case phân rã phân hệ ứng viên')
text('Ứng viên quản lý thông tin cá nhân và các bản CV, sau đó dùng CV để nộp đơn. Sau khi nộp, ứng viên theo dõi phản hồi, rút đơn '
     'khi đơn chưa có kết quả và trả lời lời mời phỏng vấn.')
figure('uc_ungvien', 'Use case phân rã phân hệ ứng viên', 12.5)
h3('Biểu đồ use case phân rã phân hệ nhà tuyển dụng')
text('Nhà tuyển dụng không sử dụng chức năng tìm việc. Trọng tâm của phân hệ này là đăng tin tìm ứng viên và xử lý hồ sơ nhận được. '
     'Mỗi nhà tuyển dụng chỉ thao tác được trên tin và hồ sơ thuộc công ty của mình.')
figure('uc_ntd', 'Use case phân rã phân hệ nhà tuyển dụng', 12.5)
h3('Biểu đồ use case phân rã phân hệ quản trị')
figure('uc_admin', 'Use case phân rã phân hệ quản trị', 11.5)
h3('Quy trình nghiệp vụ')
text('Quy trình chính bắt đầu khi nhà tuyển dụng tạo hồ sơ công ty và đăng tin. Tin ở trạng thái chờ duyệt cho đến khi quản trị viên '
     'chấp thuận. Ứng viên tìm tin, chọn CV và nộp đơn. Nhà tuyển dụng xem hồ sơ, chuyển sang xem xét, có thể hẹn phỏng vấn, cuối cùng '
     'quyết định nhận hoặc từ chối. Hình dưới thể hiện luồng thành công; ở mỗi bước, tin hoặc đơn đều có thể bị từ chối.')
figure('quytrinh', 'Biểu đồ hoạt động của quy trình tuyển dụng', 14.0)
h3('Vòng đời của tin tuyển dụng và đơn ứng tuyển')
text('Tin tuyển dụng có bốn trạng thái. Khi nhà tuyển dụng sửa một tin, tin quay về chờ duyệt để tránh việc đổi nội dung sau khi đã '
     'được chấp thuận. Tin quá hạn nộp hồ sơ không còn hiển thị công khai.')
figure('tt_tin', 'Biểu đồ trạng thái của tin tuyển dụng')
text('Đơn ứng tuyển có năm trạng thái. Hệ thống chỉ cho phép các bước chuyển hợp lệ. Ba trạng thái được nhận, bị từ chối và đã rút là '
     'trạng thái cuối. Quyền rút đơn chỉ thuộc về ứng viên, quyền nhận hoặc từ chối chỉ thuộc về nhà tuyển dụng.')
figure('tt_don', 'Biểu đồ trạng thái của đơn ứng tuyển')
h2('Đặc tả chức năng')
text('Mục này đặc tả các use case quan trọng nhất của hệ thống.')
h3('Đăng ký và đăng nhập')
usecase('Đăng ký, đăng nhập', 'Khách', 'Chưa đăng nhập.',
        '1. Khách chọn Đăng ký, nhập họ tên, email, mật khẩu và vai trò.\n2. Hệ thống kiểm tra dữ liệu, băm mật khẩu và tạo tài khoản.\n3. Người dùng đăng nhập bằng email và mật khẩu.\n4. Hệ thống đưa người dùng tới khu vực theo vai trò.',
        'Email đã được dùng hoặc dữ liệu không hợp lệ: báo lỗi tại ô tương ứng.\nSai mật khẩu hoặc tài khoản bị khóa: từ chối đăng nhập.\nKhông chọn được vai trò quản trị viên.',
        'Phiên đăng nhập được tạo.')
h3('Đăng tin tuyển dụng')
usecase('Đăng tin tuyển dụng', 'Nhà tuyển dụng', 'Đã đăng nhập và đã có hồ sơ công ty.',
        '1. Chọn "Đăng bài tìm ứng viên".\n2. Nhập vị trí, điểm nổi bật, nhóm vị trí, yêu cầu, kỹ năng, mô tả, khu vực, lương, hạn nộp.\n3. Gửi duyệt.\n4. Hệ thống lưu tin ở trạng thái chờ duyệt.',
        'Thiếu trường bắt buộc, lương tối đa nhỏ hơn lương tối thiểu hoặc hạn nộp ở quá khứ: báo lỗi, giữ lại dữ liệu đã nhập.',
        'Tin mới xuất hiện trong danh sách chờ duyệt.')
h3('Duyệt tin tuyển dụng')
usecase('Duyệt tin tuyển dụng', 'Quản trị viên', 'Có tin đang chờ duyệt.',
        '1. Mở danh sách tin chờ duyệt.\n2. Xem trước nội dung tin.\n3. Chọn Duyệt hoặc Từ chối.\n4. Hệ thống cập nhật trạng thái tin.',
        'Tin không còn ở trạng thái chờ duyệt: báo xung đột, không thay đổi.',
        'Tin được duyệt hiển thị công khai.')
h3('Tìm kiếm việc làm')
usecase('Tìm kiếm việc làm', 'Khách, ứng viên', 'Không.',
        '1. Mở trang Việc làm.\n2. Chọn nhóm vị trí, khu vực, kỹ năng hoặc nhập từ khóa.\n3. Hệ thống hiển thị các tin phù hợp, mỗi trang 12 tin.\n4. Bấm vào thẻ tin để xem chi tiết.',
        'Không có tin phù hợp: thông báo và gợi ý bỏ bớt điều kiện. Chọn nhiều kỹ năng thì tin chỉ cần khớp một kỹ năng.',
        'Lượt xem của tin tăng khi người khác ngoài chủ tin mở trang chi tiết.')
h3('Ứng tuyển')
usecase('Ứng tuyển', 'Ứng viên', 'Đã đăng nhập, đã tải ít nhất một CV; tin đang mở và còn hạn.',
        '1. Mở chi tiết tin.\n2. Chọn CV.\n3. Bấm Ứng tuyển.\n4. Hệ thống tạo đơn ở trạng thái đã nộp và ghi lịch sử.',
        'Đã ứng tuyển tin này: từ chối tạo đơn trùng.\nCV không thuộc người dùng: trả về không tìm thấy.',
        'Nhà tuyển dụng thấy đơn trong danh sách đang chờ.')
h3('Xử lý hồ sơ và hẹn phỏng vấn')
usecase('Xử lý hồ sơ', 'Nhà tuyển dụng', 'Có đơn ứng tuyển vào tin của công ty.',
        '1. Mở danh sách ứng viên đang chờ.\n2. Xem thông tin cá nhân, tải CV.\n3. Chuyển đơn sang xem xét.\n4. Đặt lịch phỏng vấn (tùy chọn).\n5. Chọn Nhận hoặc Từ chối.',
        'Bước chuyển trạng thái không hợp lệ hoặc hai người sửa cùng lúc: thao tác bị từ chối.\nLịch ở quá khứ hoặc thiếu địa điểm: báo lỗi.',
        'Trạng thái mới hiển thị cho ứng viên và được ghi vào lịch sử.')
h3('Hỏi đáp dưới tin tuyển dụng')
usecase('Hỏi đáp', 'Ứng viên, nhà tuyển dụng', 'Tin đang mở; người dùng đã đăng nhập.',
        '1. Ứng viên nhập câu hỏi ở cuối trang tin.\n2. Câu hỏi hiển thị công khai kèm họ tên.\n3. Công ty đăng tin trả lời.',
        'Nội dung rỗng hoặc quá 1000 ký tự: từ chối.\nCông ty khác không trả lời được. Người viết hoặc quản trị viên được xóa.',
        'Câu hỏi và câu trả lời xuất hiện dưới tin.')
h2('Yêu cầu phi chức năng')
table('Yêu cầu phi chức năng', [
    ['Nhóm', 'Yêu cầu'],
    ['An toàn', 'Mật khẩu được băm; mọi biểu mẫu có mã chống CSRF; phân quyền theo vai trò và theo chủ sở hữu dữ liệu.'],
    ['Riêng tư', 'CV và thông tin ứng viên chỉ hiển thị cho chính họ và công ty đã nhận đơn chưa rút.'],
    ['Toàn vẹn', 'Không tạo đơn trùng; chỉ chuyển trạng thái hợp lệ; cập nhật đồng thời được phát hiện.'],
    ['Dễ sử dụng', 'Giao diện tiếng Việt, thanh mục theo vai trò, thẻ tin làm nổi bật thông tin chính.'],
    ['Bảo trì', 'Mã nguồn chia tầng rõ ràng; có kiểm thử tự động.'],
    ['Giới hạn', 'File CV tối đa 5 MB; mỗi công ty tối đa 8 ảnh.']], [3.5, 11.5])

h1('Nền tảng lý thuyết và công nghệ sử dụng')
text('Chương này trình bày các công nghệ được sử dụng, tập trung vào lý do lựa chọn và cách áp dụng trong đồ án.')
h2('Ngôn ngữ Java và Spring Boot')
text('Đồ án dùng Java 21, một phiên bản hỗ trợ dài hạn. Java có kiểu tĩnh, giúp phát hiện nhiều lỗi ngay khi biên dịch, và có hệ sinh '
     'thái thư viện phong phú cho ứng dụng web.',
     'Spring Boot [1] tự cấu hình các thành phần thường dùng và nhúng sẵn máy chủ web, nhờ đó ứng dụng chạy được bằng một lệnh mà không '
     'cần cài máy chủ riêng. Cơ chế tiêm phụ thuộc (dependency injection) giúp các lớp điều khiển, nghiệp vụ và truy cập dữ liệu liên '
     'kết lỏng với nhau, dễ kiểm thử. Đồ án dùng Spring Boot 4.2.1 cùng Spring MVC để xử lý yêu cầu HTTP.')
h2('Spring Security và xác thực bằng phiên')
text('Spring Security [2] cung cấp sẵn đăng nhập bằng biểu mẫu, phân quyền theo đường dẫn, băm mật khẩu và chống CSRF. Đồ án chọn xác '
     'thực bằng phiên thay vì mã JWT vì giao diện được dựng phía máy chủ, trình duyệt tự gửi cookie phiên, và máy chủ có thể hủy phiên '
     'ngay khi khóa tài khoản.',
     'Mật khẩu được băm bằng BCrypt. Đây là hàm băm chậm có kèm muối, làm cho việc dò mật khẩu tốn kém hơn nhiều so với các hàm băm '
     'thông thường, phù hợp với khuyến nghị lưu trữ mật khẩu của OWASP [6].')
h2('Thymeleaf')
text('Thymeleaf [3] là bộ dựng khuôn mẫu phía máy chủ, có cú pháp gắn trực tiếp vào thuộc tính HTML. So với việc tách riêng giao diện '
     'bằng một thư viện JavaScript, cách này giảm đáng kể khối lượng công việc vì không phải xây dựng API và quản lý trạng thái phía '
     'trình duyệt. Văn bản đưa ra trang được tự động mã hóa ký tự đặc biệt, giúp hạn chế chèn mã độc. Phần mở rộng cho Spring Security '
     'cho phép ẩn hiện thành phần theo vai trò.')
h2('PostgreSQL, Spring Data JPA và Hibernate')
text('PostgreSQL [5] là hệ quản trị cơ sở dữ liệu quan hệ mã nguồn mở, hỗ trợ đầy đủ giao dịch và ràng buộc toàn vẹn. Dữ liệu tuyển '
     'dụng có nhiều quan hệ rõ ràng (công ty, tin, đơn, lịch hẹn) nên mô hình quan hệ là phù hợp.',
     'Spring Data JPA [4] cùng Hibernate ánh xạ lớp Java sang bảng và sinh các truy vấn thông dụng từ tên phương thức. Đồ án tắt chế độ '
     'mở phiên trong khi dựng giao diện và khai báo rõ quan hệ cần nạp bằng EntityGraph, để truy vấn được kiểm soát ở tầng dữ liệu.')
h2('HTML, CSS và các công cụ hỗ trợ')
text('Giao diện dùng HTML và CSS thuần, không dùng thư viện giao diện ngoài. Bố cục dùng flexbox và grid; phần lọc kỹ năng và các mục '
     'chi tiết thu gọn bằng thẻ details của HTML nên không cần mã JavaScript.',
     'Maven quản lý thư viện và đóng gói. H2 là cơ sở dữ liệu trong bộ nhớ dùng cho kiểm thử, giúp kiểm thử chạy độc lập với PostgreSQL. '
     'Thư viện gửi thư của Spring được dùng cho chức năng quên mật khẩu.')

h1('Phân tích và thiết kế hệ thống')
h2('Thiết kế kiến trúc')
h3('Lựa chọn kiến trúc phần mềm')
text('Đồ án áp dụng mô hình MVC kết hợp kiến trúc phân tầng. Controller nhận yêu cầu và chọn khuôn mẫu hiển thị; Service chứa quy tắc '
     'nghiệp vụ và phạm vi giao dịch; Repository truy cập cơ sở dữ liệu; Entity mô tả dữ liệu. Tầng trên chỉ gọi tầng ngay dưới, nhờ '
     'vậy quy tắc như "chỉ chủ tin mới được xử lý đơn" nằm tập trung ở tầng nghiệp vụ và truy vấn, không phụ thuộc vào giao diện.',
     'Kiến trúc vi dịch vụ không được chọn vì quy mô hệ thống nhỏ; việc tách dịch vụ sẽ làm tăng chi phí triển khai và kiểm thử mà '
     'không đem lại lợi ích tương xứng.')
h3('Thiết kế tổng quan')
figure('kientruc', 'Kiến trúc tổng thể của hệ thống', 13.0)
text('Trình duyệt gửi yêu cầu HTTP tới ứng dụng. Spring Security kiểm tra đăng nhập, quyền và mã CSRF trước khi yêu cầu đến '
     'Controller. Dữ liệu nghiệp vụ lưu trong PostgreSQL, còn file CV và ảnh lưu trong thư mục uploads trên đĩa, cơ sở dữ liệu chỉ giữ '
     'tên file. Máy chủ gửi thư là thành phần tùy chọn: khi chưa cấu hình, link đặt lại mật khẩu được ghi ra nhật ký để chạy thử.')
h3('Thiết kế gói')
figure('goi', 'Biểu đồ gói của ứng dụng')
table('Trách nhiệm của các gói', [
    ['Gói', 'Trách nhiệm'],
    ['config', 'Cấu hình bảo mật, bộ lọc tài khoản bị khóa, tạo tài khoản quản trị và dữ liệu minh họa.'],
    ['controller', 'Tiếp nhận yêu cầu, kiểm tra biểu mẫu, chuẩn bị dữ liệu cho khuôn mẫu.'],
    ['service', 'Quy tắc nghiệp vụ, kiểm tra quyền sở hữu, giao dịch.'],
    ['repository', 'Truy vấn dữ liệu bằng Spring Data JPA.'],
    ['entity', 'Các thực thể và kiểu liệt kê trạng thái.'],
    ['dto', 'Đối tượng nhận dữ liệu từ biểu mẫu kèm ràng buộc kiểm tra.']], [3.5, 11.5])
h2('Thiết kế chi tiết')
h3('Thiết kế giao diện')
text('Giao diện được thiết kế cho màn hình máy tính, dùng tông xanh dịu để đọc lâu không mỏi mắt. Các nguyên tắc chính:')
bullets('Sau khi đăng nhập có thanh mục bên trái, chỉ liệt kê chức năng của vai trò tương ứng.',
        'Nội dung được đặt trong khung để phân tách rõ các khối thông tin.',
        'Danh sách việc làm dùng thẻ gọn, làm nổi bật mức lương, khu vực, kỹ năng và điểm nổi bật do nhà tuyển dụng chọn.',
        'Trang chi tiết tóm tắt thông tin chính ở đầu; các phần dài được thu gọn.',
        'Trạng thái hồ sơ được tô màu: vàng là đang xem xét, xanh lá là được nhận, đỏ là bị từ chối.',
        'Trên màn hình rộng, hai banner bên cạnh gợi ý kỹ năng đang tuyển nhiều và công ty được xem nhiều.')
h3('Thiết kế lớp')
text('Hình dưới minh họa các lớp tham gia chức năng ứng tuyển và xử lý đơn. Quy tắc chuyển trạng thái được đặt trong kiểu liệt kê '
     'ApplicationStatus nên mọi nơi thay đổi trạng thái đều dùng chung một quy tắc.')
figure('lop', 'Biểu đồ lớp của chức năng ứng tuyển')
h3('Biểu đồ trình tự')
text('Khi ứng viên nộp đơn, tầng nghiệp vụ kiểm tra tin còn mở, CV thuộc về người dùng và chưa có đơn trùng, rồi lưu đơn cùng bản ghi '
     'lịch sử trong một giao dịch.')
figure('tq_ungtuyen', 'Biểu đồ trình tự chức năng ứng tuyển')
text('Khi đặt lịch phỏng vấn cho một đơn mới nộp, hệ thống tự chuyển đơn sang trạng thái đang xem xét. Đổi lịch thì câu trả lời của '
     'ứng viên được đặt lại để họ xác nhận lần nữa.')
figure('tq_phongvan', 'Biểu đồ trình tự chức năng đặt lịch phỏng vấn')
text('Chức năng quên mật khẩu luôn trả về cùng một thông báo dù email có tồn tại hay không, nên người ngoài không dò được tài khoản.')
figure('tq_matkhau', 'Biểu đồ trình tự chức năng đặt lại mật khẩu')
h3('Thiết kế cơ sở dữ liệu')
text('Cơ sở dữ liệu gồm 11 bảng. Bảng users lưu cả ba loại tài khoản, phân biệt bằng cột role. Mỗi nhà tuyển dụng có đúng một công ty. '
     'Bảng applications là trung tâm của nghiệp vụ, liên kết ứng viên, tin và CV đã nộp.')
figure('erd', 'Biểu đồ thực thể - liên kết')
text('Cấu trúc các bảng được mô tả dưới đây.')
def schema(name, desc, cols):
    table('Cấu trúc bảng ' + name, [['Cột', 'Kiểu dữ liệu', 'Ý nghĩa']] + [list(c) for c in cols], [3.8, 3.4, 7.8])
    text(desc)
schema('users', 'Email được chuẩn hóa về chữ thường trước khi lưu.', [
    ('id', 'bigint, PK', 'Định danh'), ('email', 'varchar(255), UQ', 'Tên đăng nhập'), ('password', 'varchar(255)', 'Mật khẩu đã băm BCrypt'),
    ('full_name', 'varchar(255)', 'Họ tên'), ('role', 'varchar(255)', 'CANDIDATE, EMPLOYER, ADMIN'), ('enabled', 'boolean', 'Sai khi tài khoản bị khóa'),
    ('phone, address', 'varchar(255)', 'Liên hệ'), ('birth_date, gender', 'date, varchar', 'Ngày sinh, giới tính'),
    ('education', 'varchar(255)', 'Học vấn'), ('experience, about', 'varchar(2000)', 'Kinh nghiệm, giới thiệu'), ('avatar_file', 'varchar(255)', 'Tên file ảnh đại diện')])
schema('companies', 'Ràng buộc duy nhất trên owner_id bảo đảm mỗi tài khoản chỉ có một công ty.', [
    ('id', 'bigint, PK', 'Định danh'), ('owner_id', 'bigint, FK, UQ', 'Tài khoản nhà tuyển dụng'), ('name', 'varchar(255)', 'Tên công ty'),
    ('address', 'varchar(255)', 'Địa chỉ'), ('description', 'varchar(2000)', 'Giới thiệu'), ('facilities', 'varchar(2000)', 'Cơ sở vật chất'),
    ('benefits', 'varchar(2000)', 'Quyền lợi')])
schema('company_images', 'File ảnh được đặt tên ngẫu nhiên.', [
    ('id', 'bigint, PK', 'Định danh'), ('company_id', 'bigint, FK', 'Công ty'), ('file_name', 'varchar(255)', 'Tên file lưu trên đĩa')])
schema('jobs', 'Danh sách kỹ năng được lưu dạng chuỗi ngăn cách bằng dấu phẩy, chọn từ danh mục cố định.', [
    ('id', 'bigint, PK', 'Định danh'), ('company_id', 'bigint, FK', 'Công ty đăng'), ('title', 'varchar(255)', 'Vị trí cần tuyển'),
    ('category, location', 'varchar(255)', 'Nhóm vị trí, khu vực'), ('description', 'varchar(4000)', 'Mô tả công việc'),
    ('requirements', 'varchar(4000)', 'Yêu cầu ứng viên'), ('skills', 'varchar(255)', 'Kỹ năng'), ('highlight', 'varchar(120)', 'Điểm nổi bật'),
    ('salary_min, salary_max', 'bigint', 'Khoảng lương (đồng)'), ('deadline', 'date', 'Hạn nộp'), ('created_at', 'timestamptz', 'Thời điểm đăng'),
    ('views', 'bigint', 'Lượt xem'), ('status', 'varchar(255)', 'PENDING, OPEN, REJECTED, CLOSED')])
schema('resumes', 'Tên gốc chỉ dùng để hiển thị; tên lưu trên đĩa do hệ thống sinh.', [
    ('id', 'bigint, PK', 'Định danh'), ('candidate_id', 'bigint, FK', 'Ứng viên'), ('file_name', 'varchar(255)', 'Tên file gốc'),
    ('storage_path', 'varchar(255)', 'Tên file trên đĩa'), ('uploaded_at', 'timestamptz', 'Thời điểm tải lên')])
schema('applications', 'Cặp (candidate_id, job_id) là duy nhất.', [
    ('id', 'bigint, PK', 'Định danh'), ('candidate_id', 'bigint, FK', 'Ứng viên'), ('job_id', 'bigint, FK', 'Tin ứng tuyển'),
    ('resume_id', 'bigint, FK', 'CV đã nộp'), ('status', 'varchar(255)', 'Trạng thái đơn'), ('applied_at', 'timestamptz', 'Thời điểm nộp'),
    ('version', 'bigint', 'Phiên bản, phát hiện sửa đồng thời')])
schema('application_history', 'Mỗi lần đơn đổi trạng thái sinh một bản ghi. Cột note để dành cho ghi chú, hiện chưa dùng.', [
    ('id', 'bigint, PK', 'Định danh'), ('application_id', 'bigint, FK', 'Đơn'), ('changed_by_id', 'bigint, FK', 'Người thực hiện'),
    ('old_status, new_status', 'varchar(255)', 'Trạng thái trước và sau'), ('note', 'varchar(255)', 'Ghi chú'), ('changed_at', 'timestamptz', 'Thời điểm')])
schema('interviews', 'Mỗi đơn có tối đa một lịch phỏng vấn.', [
    ('id', 'bigint, PK', 'Định danh'), ('application_id', 'bigint, FK, UQ', 'Đơn'), ('starts_at', 'timestamp', 'Thời gian'),
    ('place', 'varchar(255)', 'Địa điểm'), ('note', 'varchar(1000)', 'Lời nhắn'), ('response', 'varchar(255)', 'PENDING, CONFIRMED, DECLINED')])
schema('comments', 'Câu hỏi có parent_id trống; câu trả lời trỏ tới câu hỏi.', [
    ('id', 'bigint, PK', 'Định danh'), ('job_id', 'bigint, FK', 'Tin'), ('author_id', 'bigint, FK', 'Người viết'),
    ('parent_id', 'bigint, FK', 'Câu hỏi được trả lời'), ('content', 'varchar(1000)', 'Nội dung'), ('created_at', 'timestamptz', 'Thời điểm')])
schema('saved_jobs', 'Cặp (candidate_id, job_id) là duy nhất.', [
    ('id', 'bigint, PK', 'Định danh'), ('candidate_id', 'bigint, FK', 'Ứng viên'), ('job_id', 'bigint, FK', 'Tin đã lưu')])
schema('password_reset_tokens', 'Chỉ lưu mã băm của link đặt lại mật khẩu.', [
    ('id', 'bigint, PK', 'Định danh'), ('user_id', 'bigint, FK', 'Tài khoản'), ('token_hash', 'varchar(64), UQ', 'Mã băm SHA-256'),
    ('expires_at', 'timestamptz', 'Hạn dùng (30 phút)')])
h3('Thiết kế các đường dẫn chính')
table('Một số đường dẫn của hệ thống', [
    ['Phương thức và đường dẫn', 'Quyền', 'Chức năng'],
    ['GET /, /jobs, /jobs/{id}', 'Mọi người', 'Trang giới thiệu, tìm việc, chi tiết tin'],
    ['GET, POST /register, /login', 'Mọi người', 'Đăng ký, đăng nhập'],
    ['GET, POST /forgot-password, /reset-password', 'Mọi người', 'Khôi phục mật khẩu'],
    ['GET, POST /account', 'Đã đăng nhập', 'Hồ sơ cá nhân, ảnh, đổi mật khẩu'],
    ['POST /candidate/resumes', 'Ứng viên', 'Tải CV'],
    ['POST /candidate/jobs/{id}/apply', 'Ứng viên', 'Ứng tuyển'],
    ['POST /candidate/applications/{id}/withdraw', 'Ứng viên', 'Rút đơn'],
    ['POST /employer/jobs/new', 'Nhà tuyển dụng', 'Đăng tin'],
    ['POST /employer/applications/{id}/status', 'Nhà tuyển dụng', 'Đổi trạng thái đơn'],
    ['POST /employer/applications/{id}/interview', 'Nhà tuyển dụng', 'Đặt lịch phỏng vấn'],
    ['POST /jobs/{id}/comments', 'Đã đăng nhập', 'Hỏi đáp'],
    ['GET /resumes/{id}', 'Đã đăng nhập', 'Tải CV (kiểm tra quyền trong nghiệp vụ)'],
    ['POST /admin/jobs/{id}/approve, /reject', 'Quản trị viên', 'Duyệt tin'],
    ['POST /admin/users/{id}/lock, /unlock', 'Quản trị viên', 'Khóa, mở khóa']], [7.0, 3.0, 5.0])

h1('Triển khai thử nghiệm và đánh giá')
h2('Xây dựng ứng dụng')
h3('Thư viện và công cụ sử dụng')
table('Công cụ và thư viện sử dụng', [
    ['Mục đích', 'Công cụ', 'Phiên bản'],
    ['Ngôn ngữ', 'Java (JDK)', '21'], ['Khung ứng dụng', 'Spring Boot', '4.2.1'], ['Bảo mật', 'Spring Security', 'theo Spring Boot'],
    ['Giao diện', 'Thymeleaf, HTML, CSS', 'theo Spring Boot'], ['Cơ sở dữ liệu', 'PostgreSQL', '16'],
    ['CSDL kiểm thử', 'H2', 'theo Spring Boot'], ['Quản lý dự án', 'Apache Maven (wrapper)', '3.9.11'], ['Môi trường lập trình', 'IntelliJ IDEA', '2024.3']], [5.0, 6.0, 4.0])
h3('Kết quả đạt được')
src = PROJECT / 'src'
def stat(pattern, root):
    files = list((src / root).rglob(pattern))
    return [str(len(files)), str(sum(len(f.read_text(encoding='utf-8', errors='ignore').splitlines()) for f in files))]
text('Sản phẩm là một ứng dụng web đóng gói bằng Maven, gồm đầy đủ bốn phân hệ. Quy mô mã nguồn được thống kê trong bảng dưới.')
table('Thống kê mã nguồn', [['Thành phần', 'Số file', 'Số dòng'],
    ['Mã Java của ứng dụng'] + stat('*.java', 'main/java'), ['Khuôn mẫu Thymeleaf'] + stat('*.html', 'main/resources/templates'),
    ['CSS'] + stat('*.css', 'main/resources/static'), ['Mã kiểm thử'] + stat('*.java', 'test/java')], [8.0, 3.0, 4.0])
h3('Minh họa các chức năng chính')
text('Các hình dưới đây chụp từ hệ thống chạy trên máy cục bộ với dữ liệu minh họa (30 công ty, 60 tin tuyển dụng). Toàn bộ tên công '
     'ty, người dùng và số liệu trong ảnh đều là giả.')
def screen(name, label, desc, width=15.0):
    text(desc)
    figure(name, label, width)
screen('landing', 'Giao diện trang giới thiệu', 'Trang đầu tiên dành cho khách giới thiệu hệ thống, số việc làm đang mở và các nhà tuyển dụng.')
screen('register', 'Giao diện đăng ký', 'Người dùng chọn vai trò ứng viên hoặc nhà tuyển dụng khi đăng ký.', 13.0)
screen('login', 'Giao diện đăng nhập', 'Trang đăng nhập có liên kết tới chức năng quên mật khẩu.', 13.0)
screen('jobs', 'Giao diện tìm kiếm việc làm', 'Bộ lọc đặt ở đầu trang, kết quả là các thẻ tin làm nổi bật lương, khu vực, kỹ năng và điểm nổi bật.')
screen('job_detail', 'Giao diện chi tiết tin tuyển dụng', 'Đầu trang tóm tắt mức lương, khu vực, hạn nộp; bên dưới là các mục thu gọn, ảnh công ty, phần ứng tuyển và hỏi đáp.')
screen('cand_home', 'Giao diện tổng quan của ứng viên', 'Ứng viên thấy ngay số đơn đã nộp, đang chờ, được nhận, lời mời phỏng vấn và việc đã lưu.')
screen('account', 'Giao diện hồ sơ cá nhân', 'Thông tin cá nhân được công ty xem khi ứng viên nộp đơn.')
screen('cand_resumes', 'Giao diện quản lý CV', 'CV nhận các định dạng PDF, DOC, DOCX, JPG và PNG.')
screen('cand_apps', 'Giao diện theo dõi trạng thái hồ sơ', 'Mỗi đơn hiển thị phản hồi của công ty và nút rút đơn khi còn được phép.')
screen('cand_interviews', 'Giao diện lời mời phỏng vấn', 'Ứng viên xác nhận hoặc từ chối tham gia.')
screen('emp_home', 'Giao diện tổng quan của nhà tuyển dụng', 'Số liệu tổng hợp về tin, ứng viên, lịch hẹn, câu hỏi và lượt xem.')
screen('emp_company', 'Giao diện hồ sơ công ty', 'Công ty khai báo giới thiệu, cơ sở vật chất, quyền lợi và tải ảnh.')
screen('emp_jobform', 'Giao diện đăng tin tuyển dụng', 'Kỹ năng và khu vực được chọn từ danh mục để việc lọc chính xác.')
screen('emp_jobs', 'Giao diện quản lý tin đăng', 'Nhà tuyển dụng xem trạng thái, sửa, đóng tin và mở danh sách ứng viên.')
screen('emp_pending', 'Giao diện ứng viên đang chờ', 'Tại đây công ty xem thông tin, tải CV, đổi trạng thái và đặt lịch phỏng vấn.')
screen('emp_interviews', 'Giao diện lịch phỏng vấn', 'Các buổi hẹn được sắp theo thời gian kèm phản hồi của ứng viên.')
screen('emp_questions', 'Giao diện trả lời câu hỏi', 'Câu hỏi chưa trả lời được xếp lên đầu.')
screen('admin_users', 'Giao diện quản lý tài khoản', 'Quản trị viên khóa hoặc mở khóa tài khoản; tài khoản bị khóa mất phiên đăng nhập ngay.')
h2('Triển khai thử nghiệm hệ thống')
text('Hệ thống được chạy thử trên một máy tính cá nhân dùng Windows 11. Các bước triển khai:')
bullets('Cài JDK 21 và PostgreSQL, tạo cơ sở dữ liệu tên tuyendung.',
        'Khai báo biến môi trường DB_PASSWORD và ADMIN_PASSWORD (chỉ cần cho lần tạo tài khoản quản trị đầu tiên).',
        'Đặt SEED_DEMO=true nếu muốn sinh dữ liệu minh họa.',
        'Chạy lệnh mvnw spring-boot:run rồi mở http://localhost:8080.',
        'Để gửi thư thật, khai báo thêm máy chủ SMTP, tài khoản và mật khẩu qua biến môi trường.')
text('Mật khẩu cơ sở dữ liệu và thư không được ghi trong mã nguồn mà lấy từ biến môi trường. Khi chuyển sang máy khác cần sao chép '
     'cả cơ sở dữ liệu và thư mục uploads.')
h2('Kiểm thử')
h3('Phương pháp kiểm thử')
text('Đồ án dùng kiểm thử tích hợp tự động với Spring Boot Test và MockMvc: yêu cầu HTTP được gửi qua đầy đủ các tầng, dữ liệu lưu '
     'trong H2, sau đó kiểm tra mã trạng thái, chuyển hướng và nội dung trang.')
h3('Kịch bản kiểm thử')
table('Các kiểm thử tự động và kết quả', [['TT', 'Nội dung kiểm tra', 'Kết quả'],
    ['1', 'Ứng dụng khởi động được', 'Đạt'], ['2', 'Các trang công khai hiển thị khi chưa đăng nhập', 'Đạt'],
    ['3', 'Đăng ký rồi đăng nhập thành công', 'Đạt'], ['4', 'Tài khoản bị vô hiệu không đăng nhập được', 'Đạt'],
    ['5', 'Không đăng ký được vai trò quản trị; không trùng email', 'Đạt'], ['6', 'Trang bị giới hạn đúng theo vai trò', 'Đạt'],
    ['7', 'Tài khoản quản trị được tạo khi khởi động', 'Đạt'], ['8', 'Quên mật khẩu và đặt lại mật khẩu', 'Đạt'],
    ['9', 'Quản trị viên khóa và mở khóa tài khoản', 'Đạt'],
    ['10', 'Luồng đăng tin, duyệt, tìm việc, ứng tuyển, kiểm tra quyền và đóng tin', 'Đạt'],
    ['11', 'Sinh dữ liệu minh họa và hiển thị đúng', 'Đạt']], [1.5, 11.0, 2.5])
h3('Đánh giá kết quả')
text('Cả 11 kiểm thử đều đạt. Bộ kiểm thử bao phủ các luồng chính và một số trường hợp truy cập trái phép. Tuy nhiên đồ án chưa đo '
     'độ bao phủ mã, chưa kiểm thử hiệu năng khi nhiều người truy cập và chưa kiểm thử giao diện trên nhiều trình duyệt.')

h1('Các giải pháp và đóng góp nổi bật')
def solution(name, problem, fix, result):
    h2(name)
    h3('Bài toán đặt ra'); text(*problem)
    h3('Giải pháp'); text(fix[0]); bullets(*fix[1:])
    h3('Kết quả đạt được'); text(result)
solution('Quản lý vòng đời hồ sơ ứng tuyển',
    ['Một đơn ứng tuyển được hai phía cùng tác động: ứng viên có thể rút, công ty có thể xem xét, nhận hoặc từ chối. Nếu không kiểm '
     'soát, đơn đã rút vẫn có thể bị đánh dấu được nhận, một ứng viên có thể nộp hai đơn cho cùng tin, hoặc hai thao tác đồng thời ghi '
     'đè lên nhau.'],
    ['Quy tắc được bảo vệ ở nhiều tầng:',
     'Phương thức canChangeTo của ApplicationStatus định nghĩa duy nhất các bước chuyển hợp lệ.',
     'Ràng buộc duy nhất trên cặp ứng viên và tin trong cơ sở dữ liệu ngăn đơn trùng kể cả khi hai yêu cầu đến cùng lúc.',
     'Trường version (khóa lạc quan) làm cho thao tác đến sau bị từ chối nếu đơn đã bị người khác thay đổi.',
     'Mọi thay đổi trạng thái đi qua một phương thức và được ghi vào bảng lịch sử trong cùng giao dịch.'],
    'Đơn luôn ở trạng thái nhất quán và có thể truy vết ai đã đổi trạng thái, vào lúc nào.')
solution('Tải lên và bảo vệ file CV',
    ['CV chứa nhiều thông tin cá nhân. File do người dùng tải lên có thể bị đổi đuôi để đánh lừa hệ thống, tên file có thể chứa ký tự '
     'nguy hiểm, và nếu CV đặt ở thư mục công khai thì ai đoán được đường dẫn cũng tải được [7].'],
    ['Hệ thống xử lý như sau:',
     'So sánh các byte đầu của file với định dạng tương ứng phần mở rộng; với DOCX kiểm tra bên trong file nén có văn bản Word.',
     'Đặt tên lưu trữ ngẫu nhiên (UUID), không dùng tên do người dùng gửi để tạo đường dẫn; giới hạn dung lượng 5 MB.',
     'Lưu CV ngoài thư mục tĩnh, chỉ tải được qua đường dẫn có kiểm tra quyền.',
     'Chỉ chủ CV và công ty đã nhận đơn chưa rút được tải; người khác nhận phản hồi không tìm thấy.'],
    'File sai nội dung bị từ chối; CV không truy cập được bằng cách đoán đường dẫn. Hệ thống chưa quét mã độc trong file, đây là việc '
    'cần bổ sung nếu đưa vào sử dụng thực tế.')
solution('Phân quyền và an toàn tài khoản',
    ['Phân quyền theo đường dẫn chỉ ngăn được sai vai trò. Một nhà tuyển dụng vẫn có thể sửa mã số trên đường dẫn để truy cập dữ liệu '
     'của công ty khác. Ngoài ra, tài khoản bị khóa có thể vẫn còn phiên đăng nhập.'],
    ['Đồ án kết hợp các biện pháp:',
     'Phân quyền theo vai trò bằng Spring Security cho các nhóm đường dẫn ứng viên, nhà tuyển dụng, quản trị.',
     'Truy vấn dữ liệu luôn kèm email của người đang đăng nhập, nên không lấy được bản ghi của người khác.',
     'Bộ lọc riêng kiểm tra tài khoản bị khóa ở mỗi yêu cầu và hủy phiên ngay.',
     'Link đặt lại mật khẩu dùng mã ngẫu nhiên, chỉ lưu mã băm, hết hạn sau 30 phút, dùng một lần; thông báo không tiết lộ email có tồn tại.'],
    'Các truy cập trái phép trong kịch bản kiểm thử đều bị chặn.')
solution('Trình bày tin tuyển dụng gọn, dễ so sánh',
    ['Phiên bản giao diện ban đầu hiển thị nhiều chữ, người tìm việc khó nhận ra thông tin mình quan tâm, còn doanh nghiệp không có chỗ '
     'để làm nổi bật ưu điểm.'],
    ['Giao diện được thiết kế lại:',
     'Thẻ tin chỉ giữ lương, khu vực, tối đa ba kỹ năng, điểm nổi bật và số ngày còn lại.',
     'Kỹ năng ứng viên đang lọc được tô đậm ngay trên thẻ.',
     'Nhà tuyển dụng tự viết một câu điểm nổi bật tối đa 120 ký tự.',
     'Chi tiết dài chỉ mở khi người dùng bấm vào.'],
    'Một màn hình hiển thị được nhiều tin hơn và các tiêu chí chính so sánh được ngay. Đồ án chưa khảo sát người dùng để đo mức cải thiện.')

h1('Kết luận và hướng phát triển')
h2('Kết luận')
text('Đồ án đã xây dựng được hệ thống tuyển dụng trực tuyến đáp ứng các mục tiêu đặt ra: khách tìm và lọc việc làm; ứng viên quản lý '
     'CV, ứng tuyển và theo dõi phản hồi; nhà tuyển dụng đăng tin, xử lý hồ sơ và hẹn phỏng vấn; quản trị viên kiểm duyệt nội dung và '
     'quản lý tài khoản.',
     'Qua đồ án, em rèn luyện được kỹ năng phân tích yêu cầu, thiết kế cơ sở dữ liệu, tổ chức mã nguồn theo tầng, xử lý xác thực và '
     'phân quyền, viết kiểm thử tự động và trình bày báo cáo kỹ thuật.',
     'Hệ thống còn một số hạn chế: mới chạy trên máy cục bộ; chức năng gửi thư chưa được cấu hình với máy chủ thật; việc lọc tin được '
     'thực hiện trong bộ nhớ ứng dụng nên chưa phù hợp khi dữ liệu lớn; chưa có thông báo tự động; giao diện chủ yếu dành cho máy tính.')
h2('Hướng phát triển')
bullets('Chuyển lọc và phân trang xuống cơ sở dữ liệu, hỗ trợ tìm kiếm toàn văn tiếng Việt.',
        'Gợi ý việc làm và đối chiếu kỹ năng trong CV với yêu cầu tuyển dụng.',
        'Gửi thông báo trong ứng dụng và qua thư khi đơn đổi trạng thái hoặc có lịch hẹn.',
        'Triển khai lên máy chủ công khai với HTTPS, lưu file trên dịch vụ lưu trữ và sao lưu định kỳ.',
        'Tối ưu giao diện cho điện thoại; thêm trang thống kê cho quản trị viên.')

# ---------- Tài liệu tham khảo, phụ lục ----------
p = para(); p.add_run().add_break(WD_BREAK.PAGE)
title('TÀI LIỆU THAM KHẢO', toc=True)
for i, (name, url) in enumerate([
        ('VMware Tanzu, "Spring Boot Reference Documentation"', 'https://docs.spring.io/spring-boot/'),
        ('VMware Tanzu, "Spring Security Reference"', 'https://docs.spring.io/spring-security/reference/'),
        ('Thymeleaf Team, "Thymeleaf Documentation"', 'https://www.thymeleaf.org/documentation.html'),
        ('VMware Tanzu, "Spring Data JPA Reference"', 'https://docs.spring.io/spring-data/jpa/reference/'),
        ('PostgreSQL Global Development Group, "PostgreSQL Documentation"', 'https://www.postgresql.org/docs/'),
        ('OWASP, "Password Storage Cheat Sheet"', 'https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html'),
        ('OWASP, "File Upload Cheat Sheet"', 'https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html')], 1):
    para('[%d] %s. %s (truy cập ngày …/…/……).' % (i, name, url), align=WD_ALIGN_PARAGRAPH.LEFT).paragraph_format.first_line_indent = 0
p = para(); p.add_run().add_break(WD_BREAK.PAGE)
title('PHỤ LỤC', toc=True)
para('A. Danh mục giá trị dùng để lọc', bold=True)
text('Nhóm vị trí, kỹ năng và khu vực được định nghĩa tập trung trong lớp Catalog, dùng chung cho biểu mẫu đăng tin và bộ lọc tìm kiếm.')
para('B. Nguồn ảnh minh họa', bold=True)
text('Ảnh công ty trong dữ liệu minh họa lấy từ Wikimedia Commons với giấy phép CC0 hoặc phạm vi công cộng; danh sách nguồn nằm trong '
     'file src/main/resources/demo-images/CREDITS.txt của mã nguồn. Logo công ty do hệ thống tự vẽ từ chữ cái đầu.')

doc.save(OUTPUT)
print('ok')
