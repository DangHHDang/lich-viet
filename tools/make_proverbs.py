"""Writes app/src/com/encorelich/Proverbs.java: one saying per day for the foot of the day page, at least 365 so a
year has no repeat. Vietnamese folk sayings, then Chinese sayings and sages, then proverbs from other countries,
each with where it comes from (empty for Vietnamese folk sayings). Checks for duplicates and overlong lines.

    python make_proverbs.py <project folder>
"""
import os
import sys

VN = [
    "Có công mài sắt, có ngày nên kim.", "Uống nước nhớ nguồn.", "Ăn quả nhớ kẻ trồng cây.",
    "Một cây làm chẳng nên non, ba cây chụm lại nên hòn núi cao.", "Đi một ngày đàng, học một sàng khôn.",
    "Lá lành đùm lá rách.", "Gần mực thì đen, gần đèn thì rạng.", "Tốt gỗ hơn tốt nước sơn.",
    "Thương người như thể thương thân.", "Không thầy đố mày làm nên.", "Học ăn, học nói, học gói, học mở.",
    "Nước chảy đá mòn.", "Chớ thấy sóng cả mà ngã tay chèo.",
    "Công cha như núi Thái Sơn, nghĩa mẹ như nước trong nguồn chảy ra.",
    "Bầu ơi thương lấy bí cùng, tuy rằng khác giống nhưng chung một giàn.", "Kiến tha lâu cũng đầy tổ.",
    "Tiên học lễ, hậu học văn.", "Giấy rách phải giữ lấy lề.", "Đói cho sạch, rách cho thơm.",
    "Lời nói chẳng mất tiền mua, lựa lời mà nói cho vừa lòng nhau.", "Thất bại là mẹ thành công.", "Có chí thì nên.",
    "Một điều nhịn, chín điều lành.", "Cẩn tắc vô áy náy.", "Năng nhặt chặt bị.", "Ở hiền gặp lành.",
    "Trăm hay không bằng tay quen.", "Mưa dầm thấm lâu.", "Cây có cội, nước có nguồn.", "Ăn có nhai, nói có nghĩ.",
    "Học thầy không tày học bạn.", "Muốn biết phải hỏi, muốn giỏi phải học.", "Sai một li, đi một dặm.",
    "Lửa thử vàng, gian nan thử sức.",
    "Nhiễu điều phủ lấy giá gương, người trong một nước phải thương nhau cùng.", "Anh em như thể tay chân.",
    "Ăn vóc học hay.", "Chim có tổ, người có tông.", "Muốn sang thì bắc cầu kiều, muốn con hay chữ thì yêu lấy thầy.",
    "Một con ngựa đau, cả tàu bỏ cỏ.", "Có làm thì mới có ăn.", "Tích tiểu thành đại.", "Chậm mà chắc.",
    "Biết người biết ta, trăm trận trăm thắng.", "Gieo gió gặt bão.", "Lời chào cao hơn mâm cỗ.",
    "Ăn trông nồi, ngồi trông hướng.", "Một miếng khi đói bằng một gói khi no.",
    "Ăn cây nào rào cây ấy.", "Uống nước nhớ người đào giếng.", "Nhất tự vi sư, bán tự vi sư.", "Ăn ngay nói thẳng.",
    "Thuận vợ thuận chồng, tát biển Đông cũng cạn.", "Bán anh em xa, mua láng giềng gần.",
    "Một giọt máu đào hơn ao nước lã.", "Khéo ăn thì no, khéo co thì ấm.", "Cái nết đánh chết cái đẹp.",
    "Người đẹp vì lụa, lúa tốt vì phân.", "Tấc đất tấc vàng.", "Nhất nước, nhì phân, tam cần, tứ giống.",
    "Chuồn chuồn bay thấp thì mưa, bay cao thì nắng, bay vừa thì râm.", "Ráng mỡ gà, có nhà thì giữ.",
    "Tháng bảy kiến bò, chỉ lo lại lụt.", "Đêm tháng năm chưa nằm đã sáng, ngày tháng mười chưa cười đã tối.",
    "Muốn ăn thì lăn vào bếp.", "Tay làm hàm nhai, tay quai miệng trễ.", "Siêng làm thì có, siêng học thì hay.",
    "Học một biết mười.", "Ăn cơm có canh, tu hành có bạn.", "Đoàn kết là sức mạnh.", "Nói phải củ cải cũng nghe.",
    "Uốn lưỡi bảy lần trước khi nói.", "Mất lòng trước, được lòng sau.", "Thuốc đắng dã tật, sự thật mất lòng.",
    "Ăn một miếng, tiếng một đời.", "Tốt danh hơn lành áo.", "Người còn thì của còn.", "Của bền tại người.",
    "Trăm nghe không bằng một thấy.", "Cha mẹ sinh con, trời sinh tính.", "Con hơn cha là nhà có phúc.",
    "Nuôi con mới biết lòng cha mẹ.", "Mẹ già như chuối ba hương, như xôi nếp một, như đường mía lau.",
    "Ta về ta tắm ao ta, dù trong dù đục ao nhà vẫn hơn.", "Hữu xạ tự nhiên hương.", "Vàng thật không sợ lửa.",
    "Thắng không kiêu, bại không nản.", "Thua keo này, bày keo khác.", "Còn nước còn tát.",
    "Sông có khúc, người có lúc.", "Trời không phụ lòng người.", "Sau cơn mưa trời lại sáng.", "Chín bỏ làm mười.",
    "Dĩ hòa vi quý.", "Lành làm gáo, vỡ làm môi.", "Của cho không bằng cách cho.",
    "Một mặt người bằng mười mặt của.", "Nhà sạch thì mát, bát sạch ngon cơm.", "Ăn chắc mặc bền.",
    "Có bột mới gột nên hồ.", "Không ai giàu ba họ, không ai khó ba đời.",
    "Cười người chớ vội cười lâu, cười người hôm trước hôm sau người cười.", "Ở bầu thì tròn, ở ống thì dài.",
    "Nhập gia tùy tục.", "Đất lành chim đậu.", "Trâu chậm uống nước đục.", "Một nghề cho chín còn hơn chín nghề.",
    "Buôn có bạn, bán có phường.", "Người ta là hoa đất.", "Đất có lề, quê có thói.",
    "Khôn ngoan đối đáp người ngoài, gà cùng một mẹ chớ hoài đá nhau.", "Chị ngã em nâng.", "Máu chảy ruột mềm.",
    "Lá rụng về cội.", "Có đi mới đến, có học mới biết.", "Cần cù bù thông minh.", "Chọn bạn mà chơi.",
    "Lời nói gió bay, giấy trắng mực đen.", "Nói lời phải giữ lấy lời, đừng như con bướm đậu rồi lại bay.",
    "Được mùa chớ phụ ngô khoai, đến khi thất bát lấy ai bạn cùng.",
    "Ai ơi bưng bát cơm đầy, dẻo thơm một hạt đắng cay muôn phần.",
    "Cày đồng đang buổi ban trưa, mồ hôi thánh thót như mưa ruộng cày.",
    "Ai ơi chớ bỏ ruộng hoang, bao nhiêu tấc đất tấc vàng bấy nhiêu.",
    "Người có chí thì nên, nhà có nền thì vững.", "Dao có mài mới sắc, người có học mới khôn.",
    "Muốn tròn phải có khuôn, muốn vuông phải có thước.", "Trẻ cậy cha, già cậy con.",
    "Kính già, già để tuổi cho.", "Tre già măng mọc.", "Con có cha như nhà có nóc.", "Đi hỏi già, về nhà hỏi trẻ.",
    "Thức khuya mới biết đêm dài.", "Có kiêng có lành.", "Một nụ cười bằng mười thang thuốc bổ.",
    "Ăn được ngủ được là tiên.", "Phòng bệnh hơn chữa bệnh.", "Tiền nào của nấy.", "Ăn tùy nơi, chơi tùy chốn.",
    "Thùng rỗng kêu to.", "Có thực mới vực được đạo.", "Trèo cao ngã đau.", "Nhàn cư vi bất thiện.",
    "Ngồi không ăn núi cũng lở.", "Góp gió thành bão.", "Tích cốc phòng cơ.", "Gieo nhân nào gặt quả nấy.",
    "Thương nhau củ ấu cũng tròn.", "Yêu nhau mấy núi cũng trèo, mấy sông cũng lội, mấy đèo cũng qua.",
    "Râu tôm nấu với ruột bầu, chồng chan vợ húp gật đầu khen ngon.",
    "Chồng giận thì vợ bớt lời, cơm sôi nhỏ lửa chẳng đời nào khê.", "Tiên trách kỷ, hậu trách nhân.",
    "Biết thì thưa thốt, không biết thì dựa cột mà nghe.", "Văn hay chẳng luận đặt dài.",
    "Nhất cận thị, nhì cận giang.", "Mười phân vẹn mười.", "Gương vỡ lại lành.", "Trời sinh voi, trời sinh cỏ.",
    "Ăn ở có nhân, mười phần chẳng thiệt.", "Nước xa không cứu được lửa gần.", "Xa mặt cách lòng.",
    "Ăn chọn nơi, chơi chọn bạn.", "Chân cứng đá mềm.", "Tre non dễ uốn.",
    "Uốn cây từ thuở còn non, dạy con từ thuở con còn ngây thơ.", "Nhai kỹ no lâu, cày sâu tốt lúa.",
    "Tháng Giêng là tháng ăn chơi.", "Mùa nào thức nấy.", "Đầu xuôi đuôi lọt.", "Mạnh vì gạo, bạo vì tiền.",
    "Đường vô xứ Nghệ quanh quanh, non xanh nước biếc như tranh họa đồ.",
    "Gió đưa cành trúc la đà, tiếng chuông Trấn Võ, canh gà Thọ Xương.",
    "Dù ai đi ngược về xuôi, nhớ ngày giỗ Tổ mùng mười tháng ba.",
    "Rủ nhau xem cảnh Kiếm Hồ, xem cầu Thê Húc, xem chùa Ngọc Sơn.",
    "Ai ơi đã quyết thì hành, đã đan thì lận tròn vành mới thôi.",
    "Ai ơi giữ chí cho bền, dù ai xoay hướng đổi nền mặc ai.", "Một kho vàng không bằng một nang chữ.",
    "Thật thà là cha quỷ quái.", "Có cứng mới đứng đầu gió.", "Miếng trầu là đầu câu chuyện.", "Thuận buồm xuôi gió.",
    "Đi đến nơi, về đến chốn.", "Nói có sách, mách có chứng.", "Nhìn xa trông rộng.", "Cây ngay không sợ chết đứng.",
    "Nước lã mà vã nên hồ, tay không mà nổi cơ đồ mới ngoan.",
    "Trăm năm bia đá thì mòn, nghìn năm bia miệng vẫn còn trơ trơ.", "Nhất nghệ tinh, nhất thân vinh.",
    "Cái khó ló cái khôn.", "Ăn có mời, làm có khiến.", "Quân tử nhất ngôn.", "Một nghề thì sống, đống nghề thì chết.",
    "Có công thì có của.", "Hay học thì sang, hay làm thì có.",
    "Thà rằng ăn bát cơm rau, còn hơn cá thịt nói nhau nặng lời.", "Bạn bè là nghĩa tương tri, sao cho sau trước mọi bề mới nên.",
    "Ở chọn nơi, chơi chọn bạn.", "Một người lo bằng kho người làm.", "Lắm mối tối nằm không.",
    "Ăn nên đọi, nói nên lời.", "Học đi đôi với hành.", "Chữ tâm kia mới bằng ba chữ tài.",
    "Thà một phút huy hoàng rồi chợt tối, còn hơn buồn le lói suốt trăm năm.",
]

VN_AUTHORS = [
    ("Không có việc gì khó, chỉ sợ lòng không bền; đào núi và lấp biển, quyết chí ắt làm nên.", "Hồ Chí Minh"),
    ("Vì lợi ích mười năm thì phải trồng cây, vì lợi ích trăm năm thì phải trồng người.", "Hồ Chí Minh"),
    ("Không có gì quý hơn độc lập, tự do.", "Hồ Chí Minh"),
    ("Đường đi khó, không khó vì ngăn sông cách núi, mà khó vì lòng người ngại núi e sông.", "Nguyễn Bá Học"),
    ("Chữ tâm kia mới bằng ba chữ tài.", "Nguyễn Du"),
    ("Thà một phút huy hoàng rồi chợt tối, còn hơn buồn le lói suốt trăm năm.", "Xuân Diệu"),
]

CN = "Ngạn ngữ Trung Hoa"
CHINA = [
    ("Hành trình vạn dặm bắt đầu từ một bước chân.", "Lão Tử"),
    ("Học mà không suy nghĩ thì uổng công, suy nghĩ mà không học thì nguy hại.", "Khổng Tử"),
    ("Điều mình không muốn, chớ làm cho người.", "Khổng Tử"),
    ("Ba người cùng đi, ắt có người là thầy ta.", "Khổng Tử"),
    ("Biết thì nói là biết, không biết thì nói là không biết, thế mới thật là biết.", "Khổng Tử"),
    ("Ôn cũ mà biết mới, có thể làm thầy được.", "Khổng Tử"),
    ("Biết người là khôn, biết mình là sáng.", "Lão Tử"),
    ("Biết đủ thì không nhục, biết dừng thì không nguy.", "Lão Tử"),
    ("Cây to một ôm mọc từ mầm nhỏ, đài cao chín tầng dựng từ sọt đất.", "Lão Tử"),
    ("Cái mềm yếu nhất thiên hạ chế ngự được cái cứng rắn nhất.", "Lão Tử"),
    ("Cho người con cá không bằng dạy người cách câu cá.", CN),
    ("Kế một năm ở mùa xuân, kế một ngày ở buổi sáng.", CN),
    ("Một tấc thời gian một tấc vàng, tấc vàng khó mua tấc thời gian.", CN),
    ("Có duyên nghìn dặm cũng gặp nhau.", CN),
    ("Muốn nhanh thì lại không tới.", "Khổng Tử"),
    ("Ngọc không mài không thành đồ quý, người không học không biết đạo lý.", "Lễ Ký"),
    ("Đọc vạn quyển sách, đi vạn dặm đường.", CN),
    ("Ông lão biên ải mất ngựa, biết đâu chẳng phải là phúc.", CN),
    ("Kẻ sĩ ba ngày không gặp, phải nhìn bằng con mắt khác.", CN),
    ("Nước có thể chở thuyền, cũng có thể lật thuyền.", "Tuân Tử"),
    ("Núi cao còn có núi cao hơn, người giỏi còn có người giỏi hơn.", CN),
    ("Đường xa mới biết sức ngựa, ngày dài mới tỏ lòng người.", CN),
    ("Hòa khí sinh tài.", CN),
    ("Gia hòa vạn sự hưng.", CN),
    ("Học như thuyền đi ngược nước, không tiến ắt lùi.", CN),
    ("Núi sách có đường, chăm chỉ là lối; biển học không bờ, gian khổ là thuyền.", CN),
    ("Mưu sự tại nhân, thành sự tại thiên.", CN),
    ("Thiên thời không bằng địa lợi, địa lợi không bằng nhân hòa.", "Mạnh Tử"),
    ("Giàu sang không làm mê muội, nghèo hèn không làm đổi lòng, uy vũ không khuất phục được.", "Mạnh Tử"),
    ("Tình bạn của người quân tử nhạt như nước.", "Trang Tử"),
    ("Nhịn một chút sóng yên gió lặng, lùi một bước biển rộng trời cao.", CN),
    ("Biết đủ là giàu.", "Lão Tử"),
    ("Bệnh từ miệng vào, họa từ miệng ra.", CN),
    ("Một ngày làm thầy, cả đời làm cha.", CN),
    ("Ba anh thợ giày hơn một Gia Cát Lượng.", CN),
    ("Trời có lúc mưa lúc nắng, người có lúc họa lúc phúc.", CN),
    ("Mất dê rồi mới sửa chuồng, vẫn chưa phải là muộn.", CN),
    ("Một lời đã nói, bốn ngựa khó đuổi.", CN),
    ("Nước trong quá thì không có cá, người xét nét quá thì không có bạn.", CN),
    ("Muốn làm tốt việc, trước phải mài sắc công cụ.", "Khổng Tử"),
    ("Đọc sách trăm lần, nghĩa tự hiểu ra.", CN),
    ("Sống đến già, học đến già.", CN),
    ("Lấy đức báo oán.", "Lão Tử"),
    ("Người không lo xa, ắt có buồn gần.", "Khổng Tử"),
    ("Lời thật thì không hoa mỹ, lời hoa mỹ thì không thật.", "Lão Tử"),
    ("Quân tử hòa mà không đồng, tiểu nhân đồng mà không hòa.", "Khổng Tử"),
    ("Đức không cô độc, ắt có láng giềng.", "Khổng Tử"),
    ("Cây muốn lặng mà gió chẳng ngừng, con muốn phụng dưỡng mà cha mẹ chẳng còn.", CN),
    ("Có bạn từ phương xa đến, chẳng vui lắm sao.", "Khổng Tử"),
    ("Vàng dễ kiếm, tri âm khó tìm.", CN),
    ("Non xanh không đổi, nước biếc mãi trôi.", CN),
    ("Một sợi tơ không thành chỉ, một cây không thành rừng.", CN),
    ("Con người lúc mới sinh ra, bản tính vốn lành.", "Tam tự kinh"),
    ("Trẻ không học, già làm được gì.", "Tam tự kinh"),
    ("Tuổi trẻ không cố gắng, về già luống thương bi.", "Thơ cổ Trung Hoa"),
    ("Không vào hang cọp, sao bắt được cọp con.", CN),
    ("Vạn sự khởi đầu nan.", CN),
    ("Cười một cái, trẻ ra mười tuổi.", CN),
    ("Kiếm sắc nhờ mài giũa, hoa mai thơm từ giá lạnh.", CN),
    ("Mỗi ngày ta tự xét mình ba lần.", "Tăng Tử"),
    ("Học không có điểm dừng.", CN),
    ("Chim khôn chọn cây mà đậu.", CN),
    ("Hai người đồng lòng, sắc bén cắt được kim loại.", "Kinh Dịch"),
    ("Trời vận hành mạnh mẽ, người quân tử tự cường không ngừng.", "Kinh Dịch"),
    ("Biển dung trăm sông, có bao dung mới lớn.", "Lâm Tắc Từ"),
    ("Không có thước thợ, không vẽ nên vuông tròn.", "Mạnh Tử"),
    ("Thuyền đến đầu cầu ắt sẽ thẳng.", CN),
    ("Chân thành đến đâu, vàng đá cũng mở.", CN),
    ("Thắng bại là chuyện thường của nhà binh.", CN),
    ("Trăm điều thiện, chữ hiếu đứng đầu.", CN),
    ("Quen biết khắp thiên hạ, tri kỷ được mấy người.", CN),
    ("Rượu gặp tri kỷ nghìn chén vẫn ít.", CN),
    ("Giàu sang mà bất nghĩa, với ta như mây nổi.", "Khổng Tử"),
    ("Người trí vui với nước, người nhân vui với núi.", "Khổng Tử"),
    ("Lấy người làm gương, có thể biết được mất.", "Đường Thái Tông"),
    ("Một ngày không gặp như ba thu.", "Kinh Thi"),
    ("Tặng người hoa hồng, tay còn vương hương.", CN),
    ("Gặp nhau là duyên, ở bên nhau là phận.", CN),
    ("Chịu khổ trong khổ mới thành người trên người.", CN),
]

FOREIGN = [
    ("Có chí thì sẽ có đường.", "Tục ngữ Anh"),
    ("Mỗi ngày một quả táo, bác sĩ tránh xa nhà.", "Tục ngữ Anh"),
    ("Ngủ sớm, dậy sớm giúp con người khỏe mạnh, giàu có và khôn ngoan.", "Tục ngữ Anh"),
    ("Thà muộn còn hơn không.", "Tục ngữ Anh"),
    ("Có luyện tập mới thành thạo.", "Tục ngữ Anh"),
    ("Hành động nói to hơn lời nói.", "Tục ngữ Anh"),
    ("Đừng đánh giá cuốn sách qua trang bìa.", "Tục ngữ Anh"),
    ("Rome không được xây trong một ngày.", "Tục ngữ châu Âu"),
    ("Một bức tranh đáng giá ngàn lời nói.", "Tục ngữ Anh"),
    ("Thời gian là tiền bạc.", "Tục ngữ Anh"),
    ("Trung thực là chính sách tốt nhất.", "Tục ngữ Anh"),
    ("Đám mây nào cũng có viền bạc.", "Tục ngữ Anh"),
    ("Đừng khóc vì sữa đã đổ.", "Tục ngữ Anh"),
    ("Chim dậy sớm bắt được sâu.", "Tục ngữ Anh"),
    ("Đừng bỏ hết trứng vào một giỏ.", "Tục ngữ Anh"),
    ("Hoạn nạn mới biết bạn hiền.", "Tục ngữ Anh"),
    ("Nhà là nơi trái tim thuộc về.", "Tục ngữ Anh"),
    ("Không đâu bằng nhà mình.", "Tục ngữ Anh"),
    ("Tri thức là sức mạnh.", "Francis Bacon"),
    ("Chậm mà chắc thì thắng cuộc.", "Ngụ ngôn Aesop"),
    ("Nói là bạc, im lặng là vàng.", "Tục ngữ châu Âu"),
    ("Việc làm được hôm nay, đừng để đến ngày mai.", "Tục ngữ Anh"),
    ("Học không bao giờ là muộn.", "Tục ngữ Anh"),
    ("Không có tin gì là tin tốt.", "Tục ngữ Anh"),
    ("Không có bữa trưa nào miễn phí.", "Tục ngữ Mỹ"),
    ("Hãy đối xử với người khác như cách bạn muốn được đối xử.", "Quy tắc vàng"),
    ("Từng chút một, chim làm nên tổ.", "Tục ngữ Pháp"),
    ("Ai cười sau cùng, người ấy cười ngon nhất.", "Tục ngữ Pháp"),
    ("Muốn đi xa, phải biết giữ sức ngựa.", "Tục ngữ Pháp"),
    ("Kiên nhẫn và thời gian làm được nhiều hơn sức mạnh và giận dữ.", "La Fontaine"),
    ("Ngã bảy lần, đứng dậy tám lần.", "Tục ngữ Nhật"),
    ("Ngồi trên đá ba năm, đá cũng ấm.", "Tục ngữ Nhật"),
    ("Khỉ cũng có lúc rơi từ trên cây xuống.", "Tục ngữ Nhật"),
    ("Sau cơn mưa, đất càng vững.", "Tục ngữ Nhật"),
    ("Mỗi cuộc gặp gỡ chỉ có một lần trong đời, hãy trân trọng.", "Thành ngữ Nhật"),
    ("Bụi tích lại cũng thành núi.", "Tục ngữ Nhật"),
    ("Vội thì hãy đi đường vòng.", "Tục ngữ Nhật"),
    ("Phúc đến nhà người hay cười.", "Tục ngữ Nhật"),
    ("Lời nói đi có đẹp, lời nói về mới đẹp.", "Tục ngữ Hàn"),
    ("Bắt đầu là đã xong một nửa.", "Tục ngữ Hàn"),
    ("Dù trời có sập vẫn có lối thoát.", "Tục ngữ Hàn"),
    ("Mười năm, sông núi cũng đổi thay.", "Tục ngữ Hàn"),
    ("Lời ban ngày chim nghe, lời ban đêm chuột nghe.", "Tục ngữ Hàn"),
    ("Buổi sáng khôn ngoan hơn buổi tối.", "Tục ngữ Nga"),
    ("Đừng có trăm rúp, hãy có trăm người bạn.", "Tục ngữ Nga"),
    ("Xong việc rồi hãy thảnh thơi đi chơi.", "Tục ngữ Nga"),
    ("Học là ánh sáng, không học là bóng tối.", "Tục ngữ Nga"),
    ("Luyện tập làm nên người thầy giỏi.", "Tục ngữ Đức"),
    ("Giờ buổi sáng có vàng trong miệng.", "Tục ngữ Đức"),
    ("Ngăn nắp là một nửa cuộc sống.", "Tục ngữ Đức"),
    ("Ai đi thong thả thì đi chắc và đi xa.", "Tục ngữ Ý"),
    ("Giữa nói và làm là cả một biển khơi.", "Tục ngữ Ý"),
    ("Ai tìm được một người bạn là tìm được kho báu.", "Tục ngữ Ý"),
    ("Hãy cho tôi biết bạn đi với ai, tôi sẽ nói bạn là người thế nào.", "Tục ngữ Tây Ban Nha"),
    ("Ai dậy sớm, trời sẽ giúp.", "Tục ngữ Tây Ban Nha"),
    ("Từng giọt nước nhỏ rồi cũng làm đầy chiếc bình.", "Kinh Pháp Cú"),
    ("Hận thù không dập tắt được hận thù, chỉ có tình thương mới dập tắt được.", "Kinh Pháp Cú"),
    ("Dù thắng ngàn quân, không bằng tự thắng mình.", "Kinh Pháp Cú"),
    ("Hãy tin trời, nhưng nhớ buộc lạc đà.", "Tục ngữ Ả Rập"),
    ("Kiên nhẫn là chìa khóa mở ra niềm vui.", "Tục ngữ Ả Rập"),
    ("Muốn đi nhanh hãy đi một mình, muốn đi xa hãy đi cùng nhau.", "Tục ngữ châu Phi"),
    ("Phải cả một ngôi làng mới nuôi dạy được một đứa trẻ.", "Tục ngữ châu Phi"),
    ("Mưa không chỉ rơi trên một mái nhà.", "Tục ngữ châu Phi"),
    ("Ai là người giàu? Người biết vui với phần mình có.", "Châm ngôn Do Thái"),
    ("Ai là người khôn? Người học được từ mọi người.", "Châm ngôn Do Thái"),
    ("Hãy tự biết mình.", "Châm ngôn Hy Lạp cổ"),
    ("Một con én không làm nên mùa xuân.", "Aristotle"),
    ("Hãy nắm lấy ngày hôm nay.", "Horace"),
    ("Đời người ngắn ngủi, nghệ thuật trường tồn.", "Hippocrates"),
    ("Một tâm hồn minh mẫn trong một cơ thể khỏe mạnh.", "Juvenal"),
    ("Thời điểm tốt nhất để trồng cây là hai mươi năm trước; tốt thứ nhì là hôm nay.", "Châm ngôn"),
    ("Không có cơn gió nào thuận cho người không biết mình đi về đâu.", "Seneca"),
    ("Điều duy nhất không đổi là sự thay đổi.", "Heraclitus"),
    ("Cuộc sống như đi xe đạp, muốn giữ thăng bằng phải luôn tiến lên.", "Albert Einstein"),
    ("Trí tưởng tượng quan trọng hơn kiến thức.", "Albert Einstein"),
    ("Thiên tài là một phần trăm cảm hứng và chín mươi chín phần trăm mồ hôi.", "Thomas Edison"),
    ("Một tràng cười và một giấc ngủ dài là phương thuốc tốt nhất.", "Tục ngữ Ireland"),
    ("Niềm vui sẻ chia nhân đôi, nỗi buồn sẻ chia vơi một nửa.", "Tục ngữ Thụy Điển"),
    ("Một tách cà phê mời nhau, nhớ nghĩa bốn mươi năm.", "Tục ngữ Thổ Nhĩ Kỳ"),
    ("Rồi điều này cũng sẽ qua.", "Ngụ ngôn Ba Tư"),
    ("Góp nhiều cái nhỏ thành cái lớn.", "Tục ngữ Scotland"),
    ("Hôm nay chính là ngày mai mà hôm qua bạn từng lo lắng.", "Dale Carnegie"),
    ("Cánh cửa này đóng lại, cánh cửa khác sẽ mở ra.", "Tục ngữ Tây Ban Nha"),
    ("Biển lặng không làm nên thủy thủ giỏi.", "Tục ngữ Anh"),
    ("Cây lớn mọc lên từ hạt nhỏ.", "Tục ngữ Anh"),
    ("Người ta chỉ thấy rõ bằng trái tim.", "Antoine de Saint-Exupéry"),
    ("Hãy nhìn về phía mặt trời, bóng tối sẽ ở sau lưng bạn.", "Tục ngữ Maori"),
]


def java_string(s):
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    authored = {t for t, _ in VN_AUTHORS}
    rows = [(t, '') for t in VN if t not in authored] + VN_AUTHORS + CHINA + FOREIGN
    seen, out = set(), []
    for t, o in rows:
        key = t.lower().rstrip('.')
        if key in seen:
            print('trùng, bỏ:', t)
            continue
        seen.add(key)
        out.append((t, o))
    longest = sorted(out, key=lambda r: -len(r[0] + r[1]))[:5]
    print('tổng:', len(out), '· Việt Nam:', sum(1 for t, o in out if o == '' or o in {a for _, a in VN_AUTHORS}),
          '· Trung Hoa:', len(CHINA), '· nước ngoài:', len(FOREIGN))
    for t, o in longest:
        print(len(t) + len(o), t, o)
    if len(out) < 365:
        raise SystemExit('chưa đủ 365 câu: còn thiếu %d' % (365 - len(out)))
    # Spread them out so the days run Vietnamese, Chinese, foreign in turn rather than in blocks.
    vn = [r for r in out if r[1] == '' or r in VN_AUTHORS]
    other = [r for r in out if r not in vn]
    mixed = []
    while vn or other:
        for _ in range(2):
            if vn:
                mixed.append(vn.pop(0))
        if other:
            mixed.append(other.pop(0))
    body = ',\n'.join('            {%s, %s}' % (java_string(t), java_string(o)) for t, o in mixed)
    src = '''package com.encorelich;

/**
 * Sayings for the foot of the day page, as on a Vietnamese tear-off calendar: Vietnamese folk sayings, Chinese
 * sayings and sages, and proverbs from other countries, each with where it comes from (empty for Vietnamese folk
 * sayings). There are at least 365, taken in turn by date, so a year has no repeat. Generated by
 * tools/make_proverbs.py: edit the lists there, not here.
 */
final class Proverbs {
    private static final String[][] ALL = {
%s,
    };

    private Proverbs() { }

    /** The saying for a day. */
    static String forDay(int jd) {
        return ALL[jd %% ALL.length][0];
    }

    /** Where the day's saying comes from, or "" for a Vietnamese folk saying. */
    static String originForDay(int jd) {
        return ALL[jd %% ALL.length][1];
    }

    static int count() {
        return ALL.length;
    }
}
''' % body
    path = os.path.join(sys.argv[1], 'app', 'src', 'com', 'encorelich', 'Proverbs.java')
    with open(path, 'w', encoding='utf-8') as f:
        f.write(src)
    print('đã ghi', path)


main()
