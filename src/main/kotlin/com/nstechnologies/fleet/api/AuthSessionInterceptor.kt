package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.service.AuthService
import com.nstechnologies.fleet.service.LicenseService
import com.nstechnologies.fleet.service.ResourceConflictException
import com.nstechnologies.fleet.domain.AuditLog
import com.nstechnologies.fleet.repository.AuditLogRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import javax.servlet.http.HttpServletRequest
import javax.servlet.http.HttpServletResponse

@Component
class AuthSessionInterceptor(
    private val authService: AuthService,
    private val licenseService: LicenseService,
    private val auditLogRepository: AuditLogRepository,
    private val companyRepository: CompanyRepository,
    @Value("\${ns.license.enforce-actions:false}") private val enforceLicenseActions: Boolean
) : HandlerInterceptor {
    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val path = request.requestURI
        val publicRequest =
            path == "/" ||
                path == "/admin.html" ||
                path.startsWith("/admin.js") ||
                path.startsWith("/styles.css") ||
                path.startsWith("/app.js") ||
                path.startsWith("/assets/") ||
                path == "/api/auth/login" ||
                path == "/api/auth/reset-password" ||
                path == "/api/admin/login" ||
                path.startsWith("/api/admin/") ||
                (path == "/api/companies" && request.method == HttpMethod.POST.name)
        if (publicRequest || !path.startsWith("/api/")) {
            return true
        }
        val token = request.getHeader("Authorization")?.removePrefix("Bearer ")?.trim()
        if (token.isNullOrBlank()) {
            response.status = HttpServletResponse.SC_UNAUTHORIZED
            response.contentType = "application/json"
            response.writer.write("""{"message":"Login session required"}""")
            return false
        }
        val session = authService.requireValidToken(token)
        val companyId = requireNotNull(session.company.id)
        val company = companyRepository.findById(companyId).orElse(null)
        request.setAttribute("companyId", companyId)
        request.setAttribute("actor", company?.loginId ?: company?.name ?: "company-$companyId")
        if (enforceLicenseActions && requiresActiveLicense(path, request.method)) {
            try {
                licenseService.requireValidLicenseForCompany(companyId, null)
            } catch (exception: RuntimeException) {
                response.status = 402
                response.contentType = "application/json"
                response.writer.write("""{"message":"Active subscription key is required. Activate your key in the Subscription tab."}""")
                return false
            }
        }
        return true
    }

    override fun afterCompletion(request: HttpServletRequest, response: HttpServletResponse, handler: Any, ex: Exception?) {
        val method = request.method.uppercase()
        if (!request.requestURI.startsWith("/api/") || method !in setOf("POST", "PUT", "DELETE")) return
        val companyId = request.getAttribute("companyId") as? Long
        val company = companyId?.let { companyRepository.findById(it).orElse(null) }
        auditLogRepository.save(
            AuditLog(
                company = company,
                action = actionName(method, request.requestURI),
                method = method,
                path = request.requestURI,
                status = response.status,
                actor = request.getAttribute("actor") as? String ?: "system"
            )
        )
    }

    private fun actionName(method: String, path: String): String =
        when {
            path.contains("/bookings") && path.contains("/billing") -> "invoice/payment updated"
            path.contains("/bookings") && path.contains("/status") -> "shipment status changed"
            path.contains("/trucks") -> "truck changed"
            path.contains("/drivers") -> "driver changed"
            path.contains("/clients") -> "customer changed"
            path.contains("/employees") -> "employee changed"
            path.contains("/admin/licenses") -> "license changed"
            else -> "$method request"
        }

    private fun requiresActiveLicense(path: String, method: String): Boolean {
        if (method == HttpMethod.GET.name && (
                path.startsWith("/api/companies/") ||
                    path.startsWith("/api/auth/") ||
                    path.startsWith("/api/audit")
                )
        ) return false
        if (path == "/api/auth/activate-license" || path == "/api/auth/logout") return false
        if (path.startsWith("/api/admin/")) return false
        return path.startsWith("/api/employees") ||
            path.startsWith("/api/trucks") ||
            path.startsWith("/api/drivers") ||
            path.startsWith("/api/clients") ||
            path.startsWith("/api/bookings") ||
            path.startsWith("/api/search") ||
            path.startsWith("/api/reports") ||
            path.startsWith("/api/users") ||
            path.startsWith("/api/backups")
    }
}

@Component
class WebConfig(private val authSessionInterceptor: AuthSessionInterceptor) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(authSessionInterceptor)
    }
}
