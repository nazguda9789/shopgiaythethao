package com.web.controller.user;

import com.web.dto.CartResponse;
import com.web.dto.ProductView;
import com.web.dto.Result;
import com.web.entity.Invoice;
import com.web.entity.InvoiceDetail;
import com.web.entity.User;
import com.web.repository.VoucherRepository;
import com.web.service.CartService;
import com.web.service.InvoiceService;
import com.web.service.LocationService;
import com.web.utils.TypeSystem;
import com.web.utils.UserUtils;
import com.web.vnpay.VNPayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class CheckoutController {

    @Autowired
    private CartService cartService;

    @Autowired
    private LocationService locationService;

    @Autowired
    private UserUtils userUtils;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private VNPayService vnPayService;

    @Value("${shipping.cost}")
    Double shippingCost;

    @GetMapping({"/checkout"})
    public String checkoutView(Model model, HttpServletRequest request, HttpSession session, RedirectAttributes redirectAttributes,@RequestParam("detail") List<Long> detailIds ){
        CartResponse cartResponse = cartService.myCartCheckout(session, detailIds);
        if(cartResponse.getCartDetails().size() == 0){
            redirectAttributes.addFlashAttribute(TypeSystem.ERROR, "Bạn chưa có sản phẩm nào trong giỏ hàng");
            return "redirect:/cart";
        }
        model.addAttribute("shippingCost", shippingCost);
        model.addAttribute("cartResponse", cartResponse);
        model.addAttribute("provinces", locationService.getAllProvincesWithWards());
        User user = userUtils.getUserWithAuthority();
        if(user != null){
            model.addAttribute("userCheckout", user);
        }
        model.addAttribute("voucherAvailable", voucherRepository.availableCheckout(cartResponse.getTotalAmount()));
        model.addAttribute("voucherNotAvailable", voucherRepository.notAvailableCheckout(cartResponse.getTotalAmount()));
        model.addAttribute("weight", cartService.getWeightCart(session, cartResponse));

        return "user/checkout";
    }

    @GetMapping({"/success-order/{code}"})
    public String checkoutPost(HttpServletRequest request, HttpSession session, Model model, RedirectAttributes redirectAttributesr,
                               @PathVariable String code, @RequestParam String token){
        Result<Invoice> result = invoiceService.findInvoiceByCodeAndToken(code,token);
        if(model.getAttribute("success") == null){
            return "redirect:/error";
        }
        if(result.isSuccess() == true){
            model.addAttribute("isCheck", true);
            model.addAttribute("invoice", result.getData());
            List<InvoiceDetail> invoiceDetails = invoiceService.getDetailByInvoiceId(result.getData().getId());
            model.addAttribute("invoiceDetails", invoiceDetails);
        }
        else{
            return "redirect:/error";
        }
        return "user/response-order";
    }

    @PostMapping({"/checkout"})
    public String checkoutPost(HttpServletRequest request, HttpSession session, RedirectAttributes redirectAttributes,
                               @RequestParam String fullName, @RequestParam String email, @RequestParam String phone, @RequestParam String province,
                               @RequestParam String ward, @RequestParam String addressDetail, @RequestParam String voucher, @RequestParam String note,@RequestParam("detail") List<Long> detailIds ){
        Result<?> result = invoiceService.createInvoice(session, request, fullName, email, phone, province, ward, addressDetail, voucher, note,detailIds);
        if(result.isSuccess() == true){
            redirectAttributes.addFlashAttribute(TypeSystem.SUCCESS,result.getMessage());
        }
        else{
            redirectAttributes.addFlashAttribute(TypeSystem.ERROR, result.getMessage());
            return "redirect:/checkout";
        }
        Invoice invoice = (Invoice) result.getData();
        return "redirect:/success-order/"+invoice.getCode()+"?token="+invoice.getToken();
    }

    @PostMapping({"/checkout-vnpay"})
    public String checkoutPostVnpay(HttpServletRequest request, HttpSession session, RedirectAttributes redirectAttributes,
                               @RequestParam String fullName, @RequestParam String email, @RequestParam String phone, @RequestParam String province,
                               @RequestParam String ward, @RequestParam String addressDetail, @RequestParam String voucher, @RequestParam String note,@RequestParam("detail") List<Long> detailIds ){
        Result<?> result = invoiceService.createInvoiceSession(session, request, fullName, email, phone, province, ward, addressDetail, voucher, note,detailIds);
        if(result.isSuccess() == false){
            redirectAttributes.addFlashAttribute(TypeSystem.ERROR, result.getMessage());
            return "redirect:/checkout";
        }
        CartResponse cartResponse = cartService.myCartCheckout(session, detailIds);
        String domain = request.getScheme() + "://" + request.getServerName()
                + (request.getServerPort() == 80 || request.getServerPort() == 443 ? "" : ":" + request.getServerPort());
        String returnUrl = domain + "/check-vnpay";
        Invoice invoice = (Invoice) result.getData();
        String orderId = String.valueOf(System.currentTimeMillis());
        String url = vnPayService.createOrder(cartResponse.getTotalAmount().intValue() + invoice.getShipCost().intValue() - invoice.getDiscount().intValue(), orderId, returnUrl);
        return "redirect:"+url;
    }

    @GetMapping({"/check-vnpay"})
    public String checkVnpay(@RequestParam("vnp_OrderInfo") String vnpOrderInfo, HttpSession session, HttpServletRequest request, RedirectAttributes redirectAttributes){
        Result<?> result = invoiceService.checkVnpay(request, session, vnpOrderInfo);
        if(result.isSuccess() == true){
            redirectAttributes.addFlashAttribute(TypeSystem.SUCCESS,result.getMessage());
        }
        else{
            redirectAttributes.addFlashAttribute(TypeSystem.ERROR, result.getMessage());
            return "redirect:/checkout";
        }
        Invoice invoice = (Invoice) result.getData();
        return "redirect:/success-order/"+invoice.getCode()+"?token="+invoice.getToken();
    }

}
